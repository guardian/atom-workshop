import React from 'react';
import {createRoot} from 'react-dom/client';

import configurePresence from './util/configurePresence';
import {configureStore} from './util/store';
import {setStore} from './util/storeAccessor';
import {paramStringToObject} from './util/urlParameters';

import {BaseApp} from './BaseApp.js';

import '../styles/main.scss';
import '@guardian/prosemirror-editor/dist/style.css';

function extractConfigFromPage() {
  const configEl = document.getElementById('config');
  if (!configEl) {
    return {};
  }
  return JSON.parse(configEl.getAttribute('data-config'));
}

const store = configureStore();

const config = extractConfigFromPage();
const presenceClient = config.presenceEnabled ? configurePresence(config.presenceDomain, config.user) : {};

setStore(store);

// Send config to store on init
store.dispatch({
  type:       'CONFIG_RECEIVED',
  config:     config,
  receivedAt: Date.now()
});

// Start presence on init
store.dispatch({
  type: 'PRESENCE_CLIENT_STARTED',
  presenceClient: presenceClient,
  receivedAt: Date.now()
});

// Get initial URL params
store.dispatch({
  type: "QUERYPARAMS_UPDATE",
  queryParams: paramStringToObject(location.search),
  receivedAt: Date.now()
});

const root = createRoot(document.getElementById('react-mount'));
root.render(<BaseApp store={store} />);