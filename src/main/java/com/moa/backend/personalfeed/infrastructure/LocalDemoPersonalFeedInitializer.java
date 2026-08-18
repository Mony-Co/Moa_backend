package com.moa.backend.personalfeed.infrastructure;

import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEmotionEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEmotionJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.TagEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.TagJpaRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("local")
public class LocalDemoPersonalFeedInitializer implements ApplicationRunner {
    private static final String DEMO_KAKAO_ID = "local-demo-user";

    private final AppUserJpaRepository appUserJpaRepository;
    private final PostEmotionJpaRepository postEmotionJpaRepository;
    private final PostJpaRepository postJpaRepository;
    private final TagJpaRepository tagJpaRepository;

    public LocalDemoPersonalFeedInitializer(
            AppUserJpaRepository appUserJpaRepository,
            PostEmotionJpaRepository postEmotionJpaRepository,
            PostJpaRepository postJpaRepository,
            TagJpaRepository tagJpaRepository
    ) {
        this.appUserJpaRepository = appUserJpaRepository;
        this.postEmotionJpaRepository = postEmotionJpaRepository;
        this.postJpaRepository = postJpaRepository;
        this.tagJpaRepository = tagJpaRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        AppUserEntity user = upsertDemoUser();
        deletePreviousDemoPosts(user);

        LocalDate today = LocalDate.now();
        PostEntity joyPost = insertPost(
                user,
                "기쁨",
                "[개발용] 오랜만에 산책을 하며 햇살을 충분히 느꼈다. 가벼운 기분으로 하루를 시작한다.",
                today
        );
        addTags(user, joyPost, List.of("산책", "일상"));

        PostEntity calmPost = insertPost(
                user,
                "평온",
                "[개발용] 잠깐 쉬어가며 차 한 잔을 마셨다. 복잡했던 마음이 조금 정리됐다.",
                today.minusDays(2)
        );
        addTags(user, calmPost, List.of("휴식", "마음"));

        PostEntity tiredPost = insertPost(
                user,
                "피곤",
                "[개발용] 할 일이 많았지만 필요한 것부터 하나씩 마무리했다.",
                today.minusDays(5)
        );
        addTags(user, tiredPost, List.of("기록", "하루"));
    }

    private AppUserEntity upsertDemoUser() {
        return appUserJpaRepository.findByKakaoId(DEMO_KAKAO_ID)
                .map(user -> {
                    user.updateDemoProfile("개발용 은정");
                    return user;
                })
                .orElseGet(() -> appUserJpaRepository.save(
                        AppUserEntity.createDemoUser(DEMO_KAKAO_ID, "개발용 은정")
                ));
    }

    private void deletePreviousDemoPosts(AppUserEntity user) {
        List<PostEntity> previousPosts = postJpaRepository
                .findByUserIdAndContentStartingWith(user.getId(), "[개발용]");
        previousPosts.forEach(PostEntity::removeAllTags);
        postJpaRepository.deleteAll(previousPosts);
    }

    private PostEntity insertPost(
            AppUserEntity user,
            String emotionCode,
            String content,
            LocalDate recordDate
    ) {
        PostEntity post = postJpaRepository.save(PostEntity.createPersonal(
                user,
                content,
                recordDate.atStartOfDay(java.time.ZoneOffset.UTC).toInstant()
        ));
        postEmotionJpaRepository.save(PostEmotionEntity.create(post, emotionCode));
        return post;
    }

    private void addTags(AppUserEntity user, PostEntity post, List<String> tagNames) {
        for (String tagName : tagNames) {
            TagEntity tag = tagJpaRepository.findByUserIdAndContent(user.getId(), tagName)
                    .orElseGet(() -> tagJpaRepository.save(TagEntity.create(user, tagName)));
            post.addTag(tag);
        }
        postJpaRepository.save(post);
    }
}
