import React from 'react';
import {PropTypes} from 'prop-types';
import {Provider} from 'react-redux';
import {createBrowserRouter, Navigate, Outlet, RouterProvider, useLocation, useParams} from 'react-router-dom';

import Page from './components/Page';
import {AtomCreateTypeSelect} from './components/AtomCreate/AtomCreateTypeSelect';
import AtomCreateGenericInfo from './components/AtomCreate/AtomCreateGenericInfo';
import AtomEdit from './components/AtomEdit/AtomEdit';
import AtomStats from './components/AtomStats/AtomStats';
import AtomList from './components/AtomList/AtomList';
import ExternalAtom from './components/ExternalAtom/ExternalAtom';
import AtomRoot from './components/AtomRoot/AtomRoot';
import ContentSuggestions from './components/ContentSuggestions/ContentSuggestions';
import CommonsDivisions from './components/CommonsDivisions/CommonsDivisions';

import {loadToolsAuditPixel} from './tools-audit-pixel';
import {setRouter} from './util/router';
import {paramStringToObject} from './util/urlParameters';
import _isEqual from 'lodash/isEqual';

function withRouteParams(Component, passOutlet = false) {
  return function RouteWrapper() {
    const routeParams = useParams();
    const location = useLocation();
    return (
      <Component routeParams={routeParams} location={location}>
        {passOutlet ? <Outlet /> : null}
      </Component>
    );
  };
}

const PageRoute = withRouteParams(Page, true);
const AtomRootRoute = withRouteParams(AtomRoot, true);
const AtomCreateGenericInfoRoute = withRouteParams(AtomCreateGenericInfo);
const AtomEditRoute = withRouteParams(AtomEdit);
const AtomStatsRoute = withRouteParams(AtomStats);
const ExternalAtomRoute = withRouteParams(ExternalAtom);

const router = createBrowserRouter([
  {
    path: '/',
    element: <PageRoute />,
    children: [
      { index: true, element: <Navigate to="/find" replace /> },
      { path: 'find', element: <AtomList /> },
      { path: 'create', element: <AtomCreateTypeSelect /> },
      { path: 'create/:atomType', element: <AtomCreateGenericInfoRoute /> },
      {
        path: 'atoms/:atomType/:id',
        element: <AtomRootRoute />,
        children: [
          { path: 'edit', element: <AtomEditRoute /> },
          { path: 'stats', element: <AtomStatsRoute /> }
        ]
      },
      { path: 'external-atoms/:atomType/:id/link', element: <ExternalAtomRoute /> },
      { path: 'suggestions', element: <ContentSuggestions /> },
      { path: 'commonsdivisions', element: <CommonsDivisions /> }
    ]
  }
]);

setRouter(router);

export const BaseApp = (props) => {
  React.useEffect(() => {
    const trackPath = loadToolsAuditPixel();
    trackPath(window.location.pathname);
    return router.subscribe((state) => {
      trackPath(state.location.pathname);
      const urlSearchParams = paramStringToObject(state.location.search);
      if (!_isEqual(urlSearchParams, props.store.getState().queryParams)) {
        props.store.dispatch({
          type: 'QUERYPARAMS_UPDATE',
          queryParams: urlSearchParams,
          receivedAt: Date.now()
        });
      }
    });
  }, [props.store]);
  return (
    <Provider store={props.store}>
      <RouterProvider router={router} />
    </Provider>
  );
};

BaseApp.propTypes = {
  store: PropTypes.object.isRequired
};
