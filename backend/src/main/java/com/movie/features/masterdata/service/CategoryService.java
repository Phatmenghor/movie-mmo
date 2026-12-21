package com.movie.features.masterdata.service;

import com.movie.features.masterdata.dto.filter.CatalogFilter;
import com.movie.features.masterdata.dto.request.CategoryRequest;
import com.movie.features.masterdata.dto.response.CategoryResponse;
import com.movie.features.masterdata.mapper.CatalogMapper;
import com.movie.features.masterdata.models.Category;
import com.movie.features.masterdata.repository.CategoryRepository;
import com.movie.features.masterdata.specification.CatalogSpecification;
import com.movie.shared.dto.PaginationResponse;
import com.movie.shared.mapper.PaginationMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {
    private final CategoryRepository repository;
    private final CatalogMapper mapper;
    private final PaginationMapper pagination;
    private final MediaReferences media;

    public PaginationResponse<CategoryResponse> search(CatalogFilter filter) {
        return pagination.toPaginationResponse(
                repository
                        .findAll(
                                CatalogSpecification.<Category>adminNamedEntries(filter),
                                CatalogSpecification.page(filter))
                        .map(mapper::category));
    }

    public List<CategoryResponse> published() {
        return repository
                .findAll(
                        CatalogSpecification.<Category>publishedNamedEntries(),
                        Sort.by("sortOrder", "name", "catalogId"))
                .stream()
                .map(mapper::category)
                .toList();
    }

    public CategoryResponse get(long id) {
        return mapper.category(find(id));
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        return save(new Category(), request);
    }

    @Transactional
    public CategoryResponse update(long id, CategoryRequest request) {
        return save(find(id), request);
    }

    @Transactional
    public CategoryResponse delete(long id) {
        Category record = find(id);
        media.deleteReplacedPath(record.getImageUrl(), null);
        record.softDelete();
        return mapper.category(repository.saveAndFlush(record));
    }

    private Category find(long id) {
        return repository
                .findByCatalogIdAndIsDeletedFalse(id)
                .orElseThrow(
                        () ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Record not found"));
    }

    private CategoryResponse save(Category record, CategoryRequest request) {
        if (request.getImage_url() != null) {
            String image = media.asset(request.getImage_url());
            if (image != null && image.length() > 255) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Image URL exceeds 255 characters");
            }
            media.deleteReplacedPath(record.getImageUrl(), image);
            record.setImageUrl(image);
        }
        record.setName(request.getName());
        record.setNameKm(request.getName_km());
        record.setDescription(request.getDescription());
        if (request.getSort_order() != null) record.setSortOrder(request.getSort_order());
        if (request.getStatus() != null) record.setStatus(request.getStatus());
        return mapper.category(repository.saveAndFlush(record));
    }
}
