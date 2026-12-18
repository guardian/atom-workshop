import {PropTypes} from 'prop-types';
import React from 'react';
import { connect } from 'react-redux';
import {Link} from 'react-router-dom';
import {atomPropType} from '../../constants/atomPropType';
import BrowseHeader from './BrowseHeader';
import EditHeader from './EditHeader';

//REDUX CONNECTIONS

class Header extends React.Component {

  static propTypes = {
    atom: atomPropType,
    presence: PropTypes.bool,
    config: PropTypes.shape({
      isEmbedded: PropTypes.bool.isRequired
    }),
    isFindPage: PropTypes.bool.isRequired
  };

  render () {

    return (
        <div className={this.props.config.isEmbedded ? 'toolbar toolbar--embedded' : 'toolbar'}>
          {!this.props.config.isEmbedded ?
            <header className="toolbar__container">
              <Link className="toolbar__title" to="/">
                <div className="toolbar__page-icon"></div>
                <div className="toolbar__logo"></div>
                <div className="toolbar__title__hover-state">
                  <span className="toolbar__title__hover-state__title">
                    Back to <strong>dashboard</strong>
                  </span>
                </div>
              </Link>
            </header>
          : false}
          {this.props.isFindPage ? <BrowseHeader /> : <EditHeader atom={this.props.atom} presence={this.props.presence}/>}
        </div>
    );
  }
}

function mapStateToProps(state) {
  return {
    atom: state.atom,
    config: state.config
  };
}

export default connect(mapStateToProps)(Header);
