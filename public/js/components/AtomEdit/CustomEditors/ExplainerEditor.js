import {PropTypes} from 'prop-types';
import React from 'react';
import {atomPropType} from '../../../constants/atomPropType';
import FormFieldsRichTextEditor from '../../FormFields/FormFieldRichTextEditor';
import FormFieldTextInput from '../../FormFields/FormFieldTextInput';
import {ManagedField, ManagedForm} from '../../ManagedEditor';

export class ExplainerEditor extends React.Component {

  static propTypes = {
    atom: atomPropType.isRequired,
    onUpdate: PropTypes.func.isRequired,
    onFormErrorsUpdate: PropTypes.func
  };

  render() {
    return (<ManagedForm data={this.props.atom} updateData={this.props.onUpdate} onFormErrorsUpdate={this.props.onFormErrorsUpdate} formName="explainerEditor">
      <ManagedField fieldLocation="data.explainer.title" name="Explainer Title" isRequired={true}>
        <FormFieldTextInput/>
      </ManagedField>
      <ManagedField fieldLocation="data.explainer.body" name="Body">
        <FormFieldsRichTextEditor showWordCount={true} suggestedLength={100}/>
      </ManagedField>
    </ManagedForm>);
  }
}
