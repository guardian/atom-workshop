import {PropTypes} from 'prop-types';
import React from 'react';
import { errorPropType } from '../../../../constants/errorPropType';
import { tooLongMsg, wordLimits } from '../../../../util/wordLimits';
import FormFieldsRichTextEditor from '../../../FormFields/FormFieldRichTextEditor';
import FormFieldTextInput from '../../../FormFields/FormFieldTextInput';
import { ManagedField, ManagedForm } from '../../../ManagedEditor';
import ShowErrors from '../../../Utilities/ShowErrors';

export class ProfileItem extends React.Component {
  static propTypes = {
    fieldLabel: PropTypes.string,
    fieldErrors: PropTypes.arrayOf(errorPropType),
    fieldName: PropTypes.string,
    fieldValue: PropTypes.shape({
      title: PropTypes.string,
      body: PropTypes.string,
    }),
    fieldPlaceholder: PropTypes.string,
    onUpdateField: PropTypes.func,
    onFormErrorsUpdate: PropTypes.func,
  };

  updateItem = item => {
    this.props.onUpdateField(item);
  };

  render() {
    const value = this.props.fieldValue || {
      title: null,
      body: '-',
    };
    return (
      <div className="form__field form__field--nested">
        <ManagedForm
          data={value}
          updateData={this.updateItem}
          onFormErrorsUpdate={this.props.onFormErrorsUpdate}
          formName="profileEditor"
        >
          <ManagedField fieldLocation="title" name="Title">
            <FormFieldTextInput />
          </ManagedField>
          <ManagedField fieldLocation="body" name="Body" isRequired={true}>
            <FormFieldsRichTextEditor
              showWordCount={true}
              showToolbar={true}
              suggestedLength={wordLimits.default}
              tooLongMsg={tooLongMsg(wordLimits.default)}
            />
          </ManagedField>
        </ManagedForm>
        <ShowErrors errors={this.props.fieldErrors} />
      </div>
    );
  }
}
