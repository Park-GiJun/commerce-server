package com.gijun.commerce.display.domain.display.exception

import com.gijun.commerce.display.shared.domain.exception.DisplayErrorCode
import com.gijun.commerce.kernel.exception.UnprocessableException

class DisplayPeriodEndedException(
    id: String,
) : UnprocessableException(
        errorCode = DisplayErrorCode.DISPLAY_PERIOD_ENDED,
        message = "끝 시각이 지난 것은 공개할 수 없다: id=$id",
    )
