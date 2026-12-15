package com.hnv.racodesk.auth.repository;

import com.hnv.racodesk.auth.entity.TokenBlacklist;
import org.springframework.data.jpa.repository.JpaRepository;

/** Dọn dòng hết hạn do EVENT ev_cleanup_token_blacklist của MySQL đảm nhiệm (không dùng @Scheduled). */
public interface TokenBlacklistRepository extends JpaRepository<TokenBlacklist, String> {}
