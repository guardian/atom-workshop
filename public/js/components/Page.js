import React from 'react';
import {PropTypes} from 'prop-types';
import Header from './Header/Header';
import AppMessage from './AppMessage/AppMessage';

class Page extends React.Component {

  static propTypes = {
    children: PropTypes.element.isRequired,
    config: PropTypes.shape({
      isEmbedded: PropTypes.bool.isRequired
    }),
    error: PropTypes.string,
    location: PropTypes.shape({
      pathname: PropTypes.string.isRequired
    })
  };

  isFindPage() {
    return Boolean(this.props.location && this.props.location.pathname.startsWith('/find'));
  }

  render() {
    return (
      <div className={this.props.config.isEmbedded ? "page is-embedded" : "page"}>
        <div className="page__header">
          <Header isFindPage={this.isFindPage()} />
          <AppMessage error={this.props.error} />
        </div>
        <div className="page__content">
          {this.props.children}
        </div>
      </div>
    );
  }
}

//REDUX CONNECTIONS
import { connect } from 'react-redux';

function mapStateToProps(state) {
  return {
    config: state.config,
    error: state.error
  };
}


export default connect(mapStateToProps)(Page);
