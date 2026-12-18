
import {DatePicker} from '@guardian/stand/DatePicker';
import {fromDate, getLocalTimeZone} from '@internationalized/date';
import {PropTypes} from 'prop-types';
import React from 'react';
import { errorPropType } from '../../constants/errorPropType';
import ShowErrors from '../Utilities/ShowErrors';


export default class FormFieldDateInput extends React.Component {


  static propTypes = {
    fieldLabel: PropTypes.string,
    fieldName: PropTypes.string,
    fieldValue: PropTypes.number,
    fieldPlaceholder: PropTypes.string,
    fieldErrors: PropTypes.arrayOf(errorPropType),
    formRowClass: PropTypes.string,
    onUpdateField: PropTypes.func,
    isOutsideRange: PropTypes.func,
    placeholder: PropTypes.string
  };

  onDateChange = (calendarDate) => {
    if (calendarDate) {
      this.props.onUpdateField(calendarDate.toDate(getLocalTimeZone()).getTime());
    }
  };

  render() {
    const value = this.props.fieldValue
      ? fromDate(new Date(this.props.fieldValue), getLocalTimeZone())
      : null;

    return (
        <div className={this.props.formRowClass || "form__row"}>
          {this.props.fieldLabel ? <label htmlFor={this.props.fieldName} className="form__label">{this.props.fieldLabel}</label> : false}
          <DatePicker
            id="date_input"
            value={value}
            onChange={this.onDateChange}
          />
          <ShowErrors errors={this.props.fieldErrors}/>
        </div>

    );
  }
}
