package com.moa.backend.personalfeed.infrastructure.persistence;

import java.io.Serializable;
import java.util.Objects;

public class CommentId implements Serializable {
    private Long group;
    private Long post;

    public CommentId() {
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CommentId commentId)) {
            return false;
        }
        return Objects.equals(group, commentId.group)
                && Objects.equals(post, commentId.post);
    }

    @Override
    public int hashCode() {
        return Objects.hash(group, post);
    }
}
