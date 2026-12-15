package com.hnv.racodesk.common.utils;

import com.hnv.racodesk.common.exception.BusinessException;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class SortUtils {

    private SortUtils() {
    }

    /**
     * Chỉ cho sắp xếp theo các trường trong whitelist (tên API -> tên thuộc tính entity).
     * Trường lạ -> 400 VALIDATION_ERROR thay vì PropertyReferenceException (500). Không có sort -> dùng defaultSort.
     */
    public static Pageable sanitize(Pageable pageable, Map<String, String> allowed, Sort defaultSort) {
        Sort sort = defaultSort;
        if (pageable.getSort().isSorted()) {
            sort = Sort.by(pageable.getSort().stream().map(order -> {
                String property = allowed.get(order.getProperty());
                if (property == null) {
                    throw BusinessException.validation("sort", "Không hỗ trợ sắp xếp theo '" + order.getProperty() + "'");
                }
                return new Sort.Order(order.getDirection(), property);
            }).toList());
        }
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }
}
