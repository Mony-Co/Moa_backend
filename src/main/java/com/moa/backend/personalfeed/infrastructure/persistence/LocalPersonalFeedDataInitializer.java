package com.moa.backend.personalfeed.infrastructure.persistence;

import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("local")
@ConditionalOnProperty(name = "moa.development.seed-personal-feed", havingValue = "true")
public class LocalPersonalFeedDataInitializer implements ApplicationRunner {
    private static final String DEMO_KAKAO_ID = "local-demo-user";
    private static final String SEED_CONTENT_PREFIX = "[개발용] ";

    private final AppUserJpaRepository appUserJpaRepository;
    private final PostJpaRepository postJpaRepository;
    private final PostEmotionJpaRepository postEmotionJpaRepository;
    private final MainEmotionJpaRepository mainEmotionJpaRepository;
    private final TagJpaRepository tagJpaRepository;

    public LocalPersonalFeedDataInitializer(
            AppUserJpaRepository appUserJpaRepository,
            PostJpaRepository postJpaRepository,
            PostEmotionJpaRepository postEmotionJpaRepository,
            MainEmotionJpaRepository mainEmotionJpaRepository,
            TagJpaRepository tagJpaRepository
    ) {
        this.appUserJpaRepository = appUserJpaRepository;
        this.postJpaRepository = postJpaRepository;
        this.postEmotionJpaRepository = postEmotionJpaRepository;
        this.mainEmotionJpaRepository = mainEmotionJpaRepository;
        this.tagJpaRepository = tagJpaRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        AppUserEntity demoUser = appUserJpaRepository.findByKakaoId(DEMO_KAKAO_ID)
                .orElseGet(() -> appUserJpaRepository.save(AppUserEntity.create(DEMO_KAKAO_ID, "모아 데모")));

        if (!postJpaRepository.findByUserIdAndContentStartingWith(demoUser.getId(), SEED_CONTENT_PREFIX).isEmpty()) {
            return;
        }

        PostEntity firstPost = createPost(demoUser, "[개발용] 산책하며 천천히 마음을 정리한 날", "CALM", List.of("산책", "휴식"));
        createPost(demoUser, "[개발용] 좋아하는 음악을 들으며 기분이 한결 나아졌다", "JOY", List.of("음악", "소확행"));
        createPost(demoUser, "[개발용] 해야 할 일이 많아 조금 지친 하루", "TIRED", List.of("일상", "회복"));
        createPost(demoUser, "[개발용] 내일은 조금 더 여유롭게 시작해 보기", "ANXIETY", List.of("다짐", "마음정리"));
        mainEmotionJpaRepository.save(MainEmotionEntity.create(
                demoUser,
                firstPost,
                firstPost.getCreatedAt().atZone(java.time.ZoneOffset.UTC).toLocalDate()
        ));
    }

    private PostEntity createPost(AppUserEntity user, String content, String emotionCode, List<String> tagContents) {
        PostEntity post = postJpaRepository.save(PostEntity.createPersonal(user, content, java.time.Instant.now()));
        postEmotionJpaRepository.save(PostEmotionEntity.create(post, emotionCode));
        tagContents.forEach(tagContent -> post.addTag(
                tagJpaRepository.findByUserIdAndContent(user.getId(), tagContent)
                        .orElseGet(() -> tagJpaRepository.save(TagEntity.create(user, tagContent)))
        ));
        return post;
    }
}
