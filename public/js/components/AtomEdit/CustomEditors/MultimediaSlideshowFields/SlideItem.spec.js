import React from 'react';
import { render, fireEvent, waitFor } from '@testing-library/react';
import { SlideItem } from './SlideItem';
import { fetchCapiAtom } from '../../../../services/capi';

// A factory, as the real module pulls in panda-session, which Jest can't parse.
jest.mock('../../../../services/capi', () => ({
  fetchCapiAtom: jest.fn(() => new Promise(() => {})),
}));

const asset = (width, height) => ({
  file: `https://media.test/${width}.jpg`,
  mimeType: 'image/jpeg',
  size: width * 10,
  dimensions: { width, height },
});

const image = {
  assets: [asset(140, 84), asset(500, 300)],
  master: asset(2000, 1200),
  mediaId: 'https://api.media.test/images/abc',
};

const video = { mediaAtom: { mediaAtomId: 'video-atom-id' } };

const renderSlide = (fieldValue, onUpdateField = jest.fn()) =>
  render(
    <SlideItem
      fieldName="slides-0"
      fieldValue={fieldValue}
      onUpdateField={onUpdateField}
      gridUrl="https://media.test"
      videoBaseUrl="https://video.test"
    />
  );

test('slides with media start collapsed, showing a thumbnail and summary', () => {
  const { container } = renderSlide({
    content: { image },
    label: 'One',
    caption: 'First slide',
  });

  expect(container.querySelector('.slide__body').hidden).toBe(true);
  expect(container.querySelector('img.slide__thumbnail').getAttribute('src')).toBe(
    'https://media.test/140.jpg'
  );
  expect(container.querySelector('.slide__summary').textContent).toContain('First slide');
  expect(container.querySelector('.image-select__image-details').textContent).not.toMatch(
    /Size|Dimensions/
  );
});

test('slides whose image has only small assets still render', () => {
  const smallImage = { ...image, assets: [asset(60, 36), asset(90, 54)] };
  const { container } = renderSlide({ content: { image: smallImage } });

  expect(container.querySelector('img.slide__thumbnail').getAttribute('src')).toBe(
    'https://media.test/90.jpg'
  );
});

test('slide media can be replaced but not removed', () => {
  [{ image }, video].forEach((content) => {
    const { container } = renderSlide({ content });

    expect(container.querySelectorAll('.image-select__replace-button')).toHaveLength(1);
    expect(container.querySelectorAll('.image-select__remove-button')).toHaveLength(0);
  });
});

test('video slides show the media atom poster', async () => {
  fetchCapiAtom.mockResolvedValueOnce({
    data: { media: { posterImage: image } },
  });
  const { container } = renderSlide({
    content: { mediaAtom: { mediaAtomId: 'poster-atom-id' } },
  });

  await waitFor(() => {
    expect(fetchCapiAtom).toHaveBeenCalledWith('media', 'poster-atom-id');
    expect(container.querySelector('.slide__thumbnail--video img').getAttribute('src')).toBe(
      'https://media.test/140.jpg'
    );
  });
});

test('new slides start expanded', () => {
  const { container } = renderSlide(undefined);

  expect(container.querySelector('.slide__body').hidden).toBe(false);
  expect(container.querySelector('.slide__thumbnail--missing').textContent).toBe('No image');
});

test('clicking the header toggles the slide fields', () => {
  const { container } = renderSlide({ content: video });
  const header = container.querySelector('.slide__header');

  fireEvent.click(header);
  expect(container.querySelector('.slide__body').hidden).toBe(false);
  expect(header.getAttribute('aria-expanded')).toBe('true');

  fireEvent.click(header);
  expect(container.querySelector('.slide__body').hidden).toBe(true);
});

test('slide type radios are named per slide and follow the saved content', () => {
  const { container, rerender } = renderSlide({ content: video });
  const radios = container.querySelectorAll('input[type="radio"]');

  radios.forEach((radio) =>
    expect(radio.getAttribute('name')).toBe('slides-0-slideType')
  );
  expect(container.querySelector('input[value="video"]').checked).toBe(true);

  rerender(
    <SlideItem
      fieldName="slides-0"
      fieldValue={{ content: { image } }}
      onUpdateField={jest.fn()}
      gridUrl="https://media.test"
      videoBaseUrl="https://video.test"
    />
  );
  expect(container.querySelector('input[value="image"]').checked).toBe(true);
});

test('changing the slide type is only saved once the new media is picked', () => {
  const onUpdateField = jest.fn();
  const { container } = renderSlide(
    { content: { image }, caption: 'Kept' },
    onUpdateField
  );

  fireEvent.click(container.querySelector('input[value="video"]'));
  expect(onUpdateField).not.toHaveBeenCalled();
  expect(container.querySelector('.slide__thumbnail--missing').textContent).toBe('No video');

  fireEvent.click(container.querySelector('.image-select__button'));
  window.dispatchEvent(new MessageEvent('message', {
    origin: 'https://video.test',
    data: { atomId: 'new-video' },
  }));

  expect(onUpdateField).toHaveBeenCalledWith({
    content: { mediaAtom: { mediaAtomId: 'new-video' } },
    caption: 'Kept',
  });
});

test('switching back to the saved slide type restores its media', () => {
  const onUpdateField = jest.fn();
  const { container } = renderSlide({ content: { image } }, onUpdateField);

  fireEvent.click(container.querySelector('input[value="video"]'));
  fireEvent.click(container.querySelector('input[value="image"]'));

  expect(onUpdateField).toHaveBeenCalledTimes(1);
  expect(onUpdateField).toHaveBeenCalledWith({ content: { image } });
  expect(container.querySelector('img.slide__thumbnail').getAttribute('src')).toBe(
    'https://media.test/140.jpg'
  );
});

test('new slides are only passed up once they have media', () => {
  const onUpdateField = jest.fn();
  const { container } = renderSlide(undefined, onUpdateField);
  const captionInput = () => container.querySelector('.slide__text input');

  fireEvent.change(captionInput(), { target: { value: 'Draft caption' } });
  expect(onUpdateField).not.toHaveBeenCalled();
  expect(captionInput().value).toBe('Draft caption');

  fireEvent.click(container.querySelector('.image-select__button'));
  window.dispatchEvent(new MessageEvent('message', {
    origin: 'https://media.test',
    data: {
      image: { uri: image.mediaId, data: { ...image, metadata: {} } },
      crop: {
        data: {
          specification: { uri: image.mediaId },
          assets: image.assets.map((a) => ({ ...a, secureUrl: a.file })),
          master: { ...image.master, secureUrl: image.master.file },
        },
      },
    },
  }));

  expect(onUpdateField).toHaveBeenCalledWith(expect.objectContaining({
    caption: 'Draft caption',
    content: expect.objectContaining({
      image: expect.objectContaining({
        mediaId: image.mediaId,
      }),
    }),
  }));
});
