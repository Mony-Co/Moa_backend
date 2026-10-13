package com.moa.backend.group.api;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class SelectFriendPostReactionRequest {
    @NotBlank(message = "공감 종류를 선택해 주세요.")
    private String reactionType;
}
