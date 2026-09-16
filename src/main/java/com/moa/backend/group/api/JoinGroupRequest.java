package com.moa.backend.group.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class JoinGroupRequest {
    @NotBlank(message = "초대 코드를 입력해 주세요.")
    @Size(max = 20, message = "초대 코드는 20자 이하로 입력해 주세요.")
    private String inviteCode;
}
