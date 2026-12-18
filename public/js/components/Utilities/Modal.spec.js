import {fireEvent, render} from '@testing-library/react';
import React from 'react';
import Modal from './Modal';

test('Should render null when closed', () => {
  const {container} = render(
    <Modal isOpen={false} dismiss={() => {}}><div>Modal Contents</div></Modal>
  );
  expect(container.firstChild).toMatchSnapshot();
});

test('Should render contents when open', () => {
  const {container} = render(
    <Modal isOpen={true} dismiss={() => {}}><div>Modal Contents</div></Modal>
  );
  expect(container.firstChild).toMatchSnapshot();
});

test('Should call dismiss function when close clicked', () => {
  const dismissFn = jest.fn();
  const {container} = render(
    <Modal isOpen={true} dismiss={dismissFn}>
      <div>Modal Contents</div>
    </Modal>
  );
  fireEvent.click(container.querySelector('.modal__dismiss'));
  expect(dismissFn).toHaveBeenCalledTimes(1);
});

test('Should call dismiss function when background clicked', () => {
  const dismissFn = jest.fn();
  const {container} = render(
    <Modal isOpen={true} dismiss={dismissFn}>
      <div>Modal Contents</div>
    </Modal>
  );
  fireEvent.click(container.querySelector('.modal'));
  expect(dismissFn).toHaveBeenCalledTimes(1);
});

test('Should not call dismiss function when content clicked', () => {
  const dismissFn = jest.fn();
  const {container} = render(
    <Modal isOpen={true} dismiss={dismissFn}>
      <div>Modal Contents</div>
    </Modal>
  );
  fireEvent.click(container.querySelector('.modal__content'));
  expect(dismissFn).not.toHaveBeenCalled();
});
