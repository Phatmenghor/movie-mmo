package com.movie.features.masterdata.service;

import com.movie.features.masterdata.dto.filter.CatalogFilter;
import com.movie.features.masterdata.dto.request.MovieGroupRequest;
import com.movie.features.masterdata.dto.response.MovieGroupResponse;
import com.movie.features.masterdata.mapper.CatalogMapper;
import com.movie.features.masterdata.models.MovieGroup;
import com.movie.features.masterdata.repository.MovieGroupRepository;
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
public class MovieGroupService {
    private final MovieGroupRepository repository;
    private final CatalogMapper mapper;
    private final PaginationMapper pagination;

    public PaginationResponse<MovieGroupResponse> search(CatalogFilter filter) {
        return pagination.toPaginationResponse(
                repository
                        .findAll(
                                CatalogSpecification.<MovieGroup>adminNamedEntries(filter),
                                CatalogSpecification.page(filter))
                        .map(mapper::group));
    }

    public List<MovieGroupResponse> published() {
        return repository
                .findAll(
                        CatalogSpecification.<MovieGroup>publishedNamedEntries(),
                        Sort.by("sortOrder", "name", "catalogId"))
                .stream()
                .map(mapper::group)
                .toList();
    }

    public MovieGroupResponse get(long id) {
        return mapper.group(find(id));
    }

    @Transactional
    public MovieGroupResponse create(MovieGroupRequest request) {
        return save(new MovieGroup(), request);
    }

    @Transactional
    public MovieGroupResponse update(long id, MovieGroupRequest request) {
        return save(find(id), request);
    }

    @Transactional
    public MovieGroupResponse delete(long id) {
        MovieGroup record = find(id);
        record.softDelete();
        return mapper.group(repository.saveAndFlush(record));
    }

    private MovieGroup find(long id) {
        return repository
                .findByCatalogIdAndIsDeletedFalse(id)
                .orElseThrow(
                        () ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Record not found"));
    }

    private MovieGroupResponse save(MovieGroup record, MovieGroupRequest request) {
        record.setName(request.getName());
        record.setNameKm(request.getName_km());
        record.setDescription(request.getDescription());
        if (request.getSort_order() != null) record.setSortOrder(request.getSort_order());
        if (request.getStatus() != null) record.setStatus(request.getStatus());
        return mapper.group(repository.saveAndFlush(record));
    }
}
