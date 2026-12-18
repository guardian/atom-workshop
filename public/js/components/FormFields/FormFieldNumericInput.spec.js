import React from 'react';
import FormFieldNumericInput from './FormFieldNumericInput';
import {render, fireEvent} from '@testing-library/react';

let fieldLabel = 'test',
    fieldName = 'test',
    fieldValue= 1;

test('Should render', () => {
  const updateFn = jest.fn();
  const {container} = render(
    <FormFieldNumericInput fieldLabel={fieldLabel} fieldName={fieldName} fieldValue={fieldValue} onUpdateField={updateFn} />
  );
  expect(container.firstChild).toMatchSnapshot();
});

test('Should call update function on change', () => {
  const updateFn = jest.fn();
  const {container} = render(
    <FormFieldNumericInput fieldLabel={fieldLabel} fieldName={fieldName} fieldValue={fieldValue} onUpdateField={updateFn} />
  );

  const input = container.querySelector('input');
  fireEvent.change(input, {target: {value: ""}});
  expect(updateFn).toHaveBeenCalledWith(undefined);
  fireEvent.change(input, {target: {value: "2"}});
  expect(updateFn).toHaveBeenCalledWith(2);
});
