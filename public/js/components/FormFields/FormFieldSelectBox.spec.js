import React from 'react';
import FormFieldSelectBox from './FormFieldSelectBox';
import {render, fireEvent} from '@testing-library/react';

let fieldLabel = 'test',
    fieldName = 'test',
    fieldValue= 'test',
    selectValues = ['test', 'test1'];

test('Should render', () => {
  const updateFn = jest.fn();
  const {container} = render(
    <FormFieldSelectBox fieldLabel={fieldLabel} fieldName={fieldName} fieldValue={fieldValue} selectValues={selectValues} onUpdateField={updateFn} />
  );
  expect(container.firstChild).toMatchSnapshot();
});

test('Should call update function on change', () => {
  const updateFn = jest.fn();
  const {container} = render(
    <FormFieldSelectBox fieldLabel={fieldLabel} fieldName={fieldName} fieldValue={fieldValue} selectValues={selectValues} onUpdateField={updateFn} />
  );

  fireEvent.change(container.querySelector('select'), {target: {value: "test1"}});

  expect(updateFn).toHaveBeenCalledTimes(1);
});
