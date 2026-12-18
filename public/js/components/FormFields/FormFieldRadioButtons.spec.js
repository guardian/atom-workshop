import React from 'react';
import FormFieldRadioButtons from './FormFieldRadioButtons';
import {render, fireEvent} from '@testing-library/react';

let fieldLabel = 'test',
    fieldName = 'test',
    fieldValues = ['One', 'Two'];

test('Should render', () => {
  const updateFn = jest.fn();
  const {container} = render(
    <FormFieldRadioButtons fieldLabel={fieldLabel} fieldName={fieldName} selectValues={fieldValues} onUpdateField={updateFn} />
  );
  expect(container.firstChild).toMatchSnapshot();
});

test('Should call update function on change', () => {
  const updateFn = jest.fn();
  const {container} = render(
    <FormFieldRadioButtons fieldLabel={fieldLabel} fieldName={fieldName} selectValues={fieldValues} onUpdateField={updateFn} />
  );

  fireEvent.click(container.querySelector('input'));

  expect(updateFn).toHaveBeenCalledTimes(1);
});
