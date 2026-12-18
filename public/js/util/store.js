import {applyMiddleware, compose, createStore} from 'redux';
import thunkMiddleware from 'redux-thunk';
import {rootReducer} from '../reducers/rootReducer.js';

import {
  updateUrlFromStateChangeMiddleware
} from './storeMiddleware.js';


export function configureStore() {
  const store = createStore(
    rootReducer,
    compose(
      applyMiddleware(thunkMiddleware),
      applyMiddleware(updateUrlFromStateChangeMiddleware),
      window.devToolsExtension ? window.devToolsExtension() : f => f
    )
  );

  /* globals module:false */
  if (module.hot) {
    module.hot.accept('../reducers/rootReducer.js', () => {
        store.replaceReducer(rootReducer);
    });
  }

  return store;
}