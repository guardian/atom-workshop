import React from 'react';
import FormFieldCheckbox from './FormFieldCheckbox';
import {render, fireEvent} from '@testing-library/react';

let fieldLabel = 'test',
    fieldName = 'test',
    fieldValue = true;

test('Should render', () => {
  const updateFn = jest.fn();
  const {container} = render(
    <FormFieldCheckbox fieldLabel={fieldLabel} fieldName={fieldName} fieldValue={fieldValue} onUpdateField={updateFn} />
  );
  expect(container.firstChild).toMatchSnapshot();
});

test('Should call update function on change', () => {
  const updateFn = jest.fn();
  const {container} = render(
    <FormFieldCheckbox fieldLabel={fieldLabel} fieldName={fieldName} fieldValue={fieldValue} onUpdateField={updateFn} />
  );

  fireEvent.click(container.querySelector('input'));

  expect(updateFn).toHaveBeenCalledTimes(1);
});
