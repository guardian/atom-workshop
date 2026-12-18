import {fireEvent, render} from '@testing-library/react';
import React from 'react';
import FormFieldTextInput from './FormFieldTextInput';

let fieldLabel = 'test',
    fieldName = 'test',
    fieldValue= 'test';

test('Should render', () => {
  const updateFn = jest.fn();
  const {container} = render(
    <FormFieldTextInput fieldLabel={fieldLabel} fieldName={fieldName} fieldValue={fieldValue} onUpdateField={updateFn} />
  );
  expect(container.firstChild).toMatchSnapshot();
});

test('Should call update function on change', () => {
  const updateFn = jest.fn();
  const {container} = render(
    <FormFieldTextInput fieldLabel={fieldLabel} fieldName={fieldName} fieldValue={fieldValue} onUpdateField={updateFn} />
  );

  fireEvent.change(container.querySelector('input'), {target: {value: "updated"}});

  expect(updateFn).toHaveBeenCalledTimes(1);
});
