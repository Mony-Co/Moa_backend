package com.moa.backend.group.application;

import lombok.AllArgsConstructor;
import lombok.Getter;
import java.util.List;

@Getter
@AllArgsConstructor
public class GroupListResult {
    private final List<Group> groups;

    @Getter
    @AllArgsConstructor
    public static class Group {
        private final Long id;
        private final String name;
        private final String inviteCode;
        private final List<Member> members;

    }

    @Getter
    @AllArgsConstructor
    public static class Member {
        private final Long id;
        private final String nickname;
        private final String profileImageUrl;

    }
}
