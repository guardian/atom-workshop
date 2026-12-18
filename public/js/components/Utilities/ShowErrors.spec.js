import {render} from '@testing-library/react';
import React from 'react';
import ShowErrors from './ShowErrors';

let errors = [
  {
    title: 'test',
    message: 'This is a test'
  },
  {
    title: 'test2',
    message: 'This is a test'
  },
];

test('it should render', () => {
  const {container} = render(
    <ShowErrors errors={errors} />
  );

  expect(container.firstChild).toMatchSnapshot();
});
