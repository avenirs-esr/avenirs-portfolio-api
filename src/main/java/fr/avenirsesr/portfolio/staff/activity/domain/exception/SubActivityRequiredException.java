package fr.avenirsesr.portfolio.staff.activity.domain.exception;

import fr.avenirsesr.portfolio.common.error.domain.exception.BusinessException;
import fr.avenirsesr.portfolio.common.error.domain.model.enums.EErrorCode;

public class SubActivityRequiredException extends BusinessException {
  public SubActivityRequiredException() {
    super(EErrorCode.INVALID_ARGUMENT_TYPE, "The activity must be a sub-activity");
  }
}
