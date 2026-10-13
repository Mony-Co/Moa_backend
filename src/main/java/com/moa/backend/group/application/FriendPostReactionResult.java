package com.moa.backend.group.application;

import com.moa.backend.group.domain.ReactionType;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class FriendPostReactionResult {
    private final Long postId;
    private final List<ReactionType> myReactionTypes;
    private final long reactionCount;
    private final Map<ReactionType, Long> reactionCounts;
}
