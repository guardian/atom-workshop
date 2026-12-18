import {combineReducers } from 'redux';
import atomList from '../reducers/atomListReducer';
import atom from '../reducers/atomReducer';
import atomUsages from '../reducers/atomUsagesReducer';
import commonsDivisions from '../reducers/commonsDivisionsReducer';
import config from '../reducers/configReducer';
import error from '../reducers/errorReducer';
import externalAtom from '../reducers/externalAtomReducer';
import formErrors from '../reducers/formErrorsReducer';
import presenceClient from '../reducers/presenceClientReducer';
import presence from '../reducers/presenceReducer';
import queryParams from '../reducers/queryParamsReducer';
import saveState from '../reducers/saveStateReducer';
import searchSuggestions from '../reducers/searchSuggestionsReducer';
import suggestedContent from '../reducers/suggestedContentReducer';
import suggestionsForLatestContent from '../reducers/suggestionsForLatestContent';
import workflow from '../reducers/workflowReducer';
import audioPageData from './audioPageDataReducer';

export const rootReducer = combineReducers({
  config,
  presenceClient,
  presence,
  error,
  formErrors,
  atom,
  saveState,
  atomList,
  atomUsages,
  suggestedContent,
  suggestionsForLatestContent,
  externalAtom,
  queryParams,
  workflow,
  commonsDivisions,
  searchSuggestions,
  audioPageData
});
