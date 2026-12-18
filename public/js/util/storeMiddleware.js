import _isEqual from 'lodash/isEqual';

import {objectToParamString} from './urlParameters';
import {getRouter} from './router';

export const updateUrlFromStateChangeMiddleware = ({getState}) => (next) => (action) => {
  const prevState = getState();
  let result = next(action);
  const newState = getState();
  const router = getRouter();
  if (router && !_isEqual(prevState.queryParams, newState.queryParams)) {
    const location = router.state.location;
    const paramString = `?${objectToParamString(newState.queryParams)}`;

    if (location && paramString !== location.search) {
      router.navigate({
        pathname: location.pathname,
        search: paramString || ''
      }, { replace: true });
    }
  }

  return result;
};