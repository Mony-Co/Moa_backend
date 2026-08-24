package com.moa.backend.personalfeed.application;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import com.moa.backend.personalfeed.infrastructure.persistence.MainEmotionJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEmotionJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.TagEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.TagJpaRepository;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("local")
public class LocalPersonalPostManagementService {
    private static final String DEMO_KAKAO_ID = "local-demo-user";
    private static final Set<String> EMOTION_CODES = Set.of(
            "JOY",
            "SADNESS",
            "ANGER",
            "ANXIETY",
            "CALM",
            "TIRED"
    );

    private final PostJpaRepository postJpaRepository;
    private final PostEmotionJpaRepository postEmotionJpaRepository;
    private final MainEmotionJpaRepository mainEmotionJpaRepository;
    private final TagJpaRepository tagJpaRepository;

    public LocalPersonalPostManagementService(
            PostJpaRepository postJpaRepository,
            PostEmotionJpaRepository postEmotionJpaRepository,
            MainEmotionJpaRepository mainEmotionJpaRepository,
            TagJpaRepository tagJpaRepository
    ) {
        this.postJpaRepository = postJpaRepository;
        this.postEmotionJpaRepository = postEmotionJpaRepository;
        this.mainEmotionJpaRepository = mainEmotionJpaRepository;
        this.tagJpaRepository = tagJpaRepository;
    }

    @Transactional
    public void updatePersonalPost(
            Long postId,
            String emotionCode,
            String content,
            List<String> tags,
            String photoUrl
    ) {
        PostEntity post = findOwnedPost(postId);
        String normalizedEmotionCode = emotionCode.trim().toUpperCase(Locale.ROOT);
        if (!EMOTION_CODES.contains(normalizedEmotionCode)) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        post.getEmotions().stream()
                .findFirst()
                .ifPresentOrElse(
                        emotion -> emotion.changeEmotionName(normalizedEmotionCode),
                        () -> postEmotionJpaRepository.save(
                                com.moa.backend.personalfeed.infrastructure.persistence.PostEmotionEntity.create(
                                        post,
                                        normalizedEmotionCode
                                )
                        )
                );
        post.updateContent(content == null ? null : content.trim());
        post.updatePhotoUrl(photoUrl == null || photoUrl.isBlank() ? null : photoUrl.trim());
        post.removeAllTags();
        tags.stream()
                .map(tag -> tag.replaceFirst("^#", "").trim())
                .filter(tag -> !tag.isEmpty())
                .distinct()
                .forEach(tag -> post.addTag(findOrCreateTag(post, tag)));
    }

    private TagEntity findOrCreateTag(PostEntity post, String content) {
        return tagJpaRepository.findByUserIdAndContent(post.getUser().getId(), content)
                .orElseGet(() -> tagJpaRepository.save(TagEntity.create(post.getUser(), content)));
    }

    @Transactional
    public void delete(Long postId) {
        PostEntity post = findOwnedPost(postId);
        LocalDate recordDate = post.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate();
        mainEmotionJpaRepository.findByUserIdAndDate(post.getUser().getId(), recordDate)
                .filter(mainEmotion -> mainEmotion.getPost().getId().equals(postId))
                .ifPresent(mainEmotionJpaRepository::delete);
        mainEmotionJpaRepository.flush();
        postEmotionJpaRepository.deleteAll(post.getEmotions());
        postEmotionJpaRepository.flush();
        postJpaRepository.delete(post);
    }

    private PostEntity findOwnedPost(Long postId) {
        return postJpaRepository.findPersonalPostByIdAndUserKakaoId(postId, DEMO_KAKAO_ID)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
    }
}
