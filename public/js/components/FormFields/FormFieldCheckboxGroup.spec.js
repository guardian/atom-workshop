import {render} from '@testing-library/react';
import React from 'react';
import FormFieldCheckboxGroup from './FormFieldCheckboxGroup';

let fieldLabel = 'test',
    fieldName = 'test',
    fieldValue = ['one', 'two'],
    checkValues = ['one', 'two', 'three'];

test('Should render', () => {
  const updateFn = jest.fn();
  const {container} = render(
    <FormFieldCheckboxGroup fieldLabel={fieldLabel} fieldName={fieldName} fieldValue={fieldValue} checkValues={checkValues} onUpdateField={updateFn} />
  );
  expect(container.firstChild).toMatchSnapshot();
});
