import {PropTypes} from "prop-types";
import React from "react";
import { atomPropType } from "../../../constants/atomPropType";
import FormFieldArrayWrapper from "../../FormFields/FormFieldArrayWrapper";
import FormFieldImageSelect from "../../FormFields/FormFieldImageSelect";
import { ManagedField, ManagedForm } from "../../ManagedEditor";
import { GuideItem } from "./GuideFields/GuideItem";

export class GuideEditor extends React.Component {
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
          formName="guideEditor"
        >
          <ManagedField
            fieldLocation="data.guide.guideImage"
            name="Guide Image"
          >
            <FormFieldImageSelect gridUrl={this.props.config.gridUrl} />
          </ManagedField>
          <ManagedField fieldLocation="data.guide.items" name="Items">
            <FormFieldArrayWrapper>
              <GuideItem onFormErrorsUpdate={this.props.onFormErrorsUpdate} />
            </FormFieldArrayWrapper>
          </ManagedField>
        </ManagedForm>
      </div>
    );
  }
}
