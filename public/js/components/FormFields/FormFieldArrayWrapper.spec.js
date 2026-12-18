import {render} from '@testing-library/react';
import React from 'react';
import FormFieldArrayWrapper from './FormFieldArrayWrapper';

const Child = () => <div className="child" />;

test('renders an Add button when no maxItems is set', () => {
  const {container} = render(
    <FormFieldArrayWrapper fieldName="slides" fieldValue={[{}, {}]} onUpdateField={jest.fn()}>
      <Child />
    </FormFieldArrayWrapper>
  );

  expect(container.querySelectorAll('.form__btn-heading__add')).toHaveLength(1);
  expect(container.querySelectorAll('.form__note')).toHaveLength(0);
});

test('renders an Add button while below maxItems', () => {
  const {container} = render(
    <FormFieldArrayWrapper fieldName="slides" maxItems={10} fieldValue={[{}, {}]} onUpdateField={jest.fn()}>
      <Child />
    </FormFieldArrayWrapper>
  );

  expect(container.querySelectorAll('.form__btn-heading__add')).toHaveLength(1);
  expect(container.querySelectorAll('.form__note')).toHaveLength(0);
});

test('hides the Add button and shows a note once maxItems is reached', () => {
  const fieldValue = Array.from({ length: 10 }, () => ({}));
  const {container} = render(
    <FormFieldArrayWrapper fieldName="slides" maxItems={10} fieldValue={fieldValue} onUpdateField={jest.fn()}>
      <Child />
    </FormFieldArrayWrapper>
  );

  expect(container.querySelectorAll('.form__btn-heading__add')).toHaveLength(0);
  expect(container.querySelector('.form__note').textContent).toBe('Maximum of 10 reached');
});
