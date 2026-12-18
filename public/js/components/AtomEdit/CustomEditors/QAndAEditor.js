import {PropTypes} from 'prop-types';
import React from 'react';
import {atomPropType} from '../../../constants/atomPropType';
import FormFieldImageSelect from '../../FormFields/FormFieldImageSelect';
import {ManagedField, ManagedForm} from '../../ManagedEditor';
import {QAItem} from './QAndAFields/QAItem';


export class QAndAEditor extends React.Component {

  static propTypes = {
    atom: atomPropType.isRequired,
    onUpdate: PropTypes.func.isRequired,
    onFormErrorsUpdate: PropTypes.func,
    config: PropTypes.shape({
      gridUrl: PropTypes.string.isRequired
    }).isRequired
  };

  render () {
    return (
      <div className="form">
        <ManagedForm data={this.props.atom} updateData={this.props.onUpdate} onFormErrorsUpdate={this.props.onFormErrorsUpdate} formName="qaEditor">
          <ManagedField fieldLocation="data.qanda.item" name="Item">
            <QAItem onFormErrorsUpdate={this.props.onFormErrorsUpdate} />
          </ManagedField>
          <ManagedField fieldLocation="data.qanda.eventImage" name="Image">
            <FormFieldImageSelect gridUrl={this.props.config.gridUrl}/>
          </ManagedField>
        </ManagedForm>
      </div>
    );
  }
}
