package com.moa.backend.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "요청값을 확인해 주세요."),
    INVALID_KAKAO_TOKEN(HttpStatus.UNAUTHORIZED, "카카오 로그인을 다시 진행해 주세요."),
    KAKAO_UNAVAILABLE(HttpStatus.BAD_GATEWAY, "카카오 로그인 서비스에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다."),
    POST_NOT_FOUND(HttpStatus.NOT_FOUND, "게시글을 찾을 수 없습니다."),
    COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다."),
    COMMENT_ACCESS_DENIED(HttpStatus.FORBIDDEN, "댓글을 수정하거나 삭제할 권한이 없습니다."),
    GROUP_NOT_FOUND(HttpStatus.NOT_FOUND, "초대 코드를 확인해 주세요."),
    GROUP_ACCESS_DENIED(HttpStatus.FORBIDDEN, "해당 그룹에 접근할 권한이 없습니다."),
    GROUP_ALREADY_JOINED(HttpStatus.CONFLICT, "이미 참여 중인 그룹입니다."),
    GROUP_FULL(HttpStatus.CONFLICT, "그룹 정원이 가득 찼습니다."),
    INVALID_QUESTION_RECIPIENT(HttpStatus.BAD_REQUEST, "질문 대상은 현재 그룹의 다른 멤버를 한 명 이상 선택해 주세요."),
    QUESTION_NOT_FOUND(HttpStatus.NOT_FOUND, "질문을 찾을 수 없습니다."),
    QUESTION_ANSWER_DENIED(HttpStatus.FORBIDDEN, "이 질문에 답변할 권한이 없습니다."),
    QUESTION_ALREADY_ANSWERED(HttpStatus.CONFLICT, "이미 답변한 질문입니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus status() {
        return status;
    }

    public String message() {
        return message;
    }
}
