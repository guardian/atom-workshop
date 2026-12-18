import {PropTypes} from 'prop-types';
import React from 'react';
import { atomPropType } from '../../../constants/atomPropType';
import FormFieldArrayWrapper from '../../FormFields/FormFieldArrayWrapper';
import FormFieldImageSelect from '../../FormFields/FormFieldImageSelect';
import { ManagedField, ManagedForm } from '../../ManagedEditor';
import { ProfileItem } from './ProfileFields/ProfileItem';

export class ProfileEditor extends React.Component {
  static propTypes = {
    atom: atomPropType.isRequired,
    onUpdate: PropTypes.func.isRequired,
    onFormErrorsUpdate: PropTypes.func,
    config: PropTypes.shape({
      gridUrl: PropTypes.string.isRequired,
    }).isRequired,
  };

  render() {
    return (
      <div className="form">
        <ManagedForm
          data={this.props.atom}
          updateData={this.props.onUpdate}
          onFormErrorsUpdate={this.props.onFormErrorsUpdate}
          formName="profileEditor"
        >
          <ManagedField fieldLocation="data.profile.headshot" name="Head shot">
            <FormFieldImageSelect gridUrl={this.props.config.gridUrl} />
          </ManagedField>
          <ManagedField fieldLocation="data.profile.items" name="Items">
            <FormFieldArrayWrapper>
              <ProfileItem onFormErrorsUpdate={this.props.onFormErrorsUpdate} />
            </FormFieldArrayWrapper>
          </ManagedField>
        </ManagedForm>
      </div>
    );
  }
}
