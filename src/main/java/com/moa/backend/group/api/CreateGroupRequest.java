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
public class CreateGroupRequest {
    @NotBlank(message = "그룹 이름을 입력해 주세요.")
    @Size(max = 50, message = "그룹 이름은 50자 이하로 입력해 주세요.")
    private String name;
}
