package com.movie.features.masterdata.service;

import com.movie.features.masterdata.dto.filter.CatalogFilter;
import com.movie.features.masterdata.dto.request.MovieTypeRequest;
import com.movie.features.masterdata.dto.response.MovieTypeResponse;
import com.movie.features.masterdata.mapper.CatalogMapper;
import com.movie.features.masterdata.models.MovieType;
import com.movie.features.masterdata.repository.MovieTypeRepository;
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
public class MovieTypeService {
    private final MovieTypeRepository repository;
    private final CatalogMapper mapper;
    private final PaginationMapper pagination;

    public PaginationResponse<MovieTypeResponse> search(CatalogFilter filter) {
        return pagination.toPaginationResponse(
                repository
                        .findAll(
                                CatalogSpecification.<MovieType>adminNamedEntries(filter),
                                CatalogSpecification.page(filter))
                        .map(mapper::movieType));
    }

    public List<MovieTypeResponse> published() {
        return repository
                .findAll(
                        CatalogSpecification.<MovieType>publishedNamedEntries(),
                        Sort.by("sortOrder", "name", "catalogId"))
                .stream()
                .map(mapper::movieType)
                .toList();
    }

    public MovieTypeResponse get(long id) {
        return mapper.movieType(find(id));
    }

    @Transactional
    public MovieTypeResponse create(MovieTypeRequest request) {
        return save(new MovieType(), request);
    }

    @Transactional
    public MovieTypeResponse update(long id, MovieTypeRequest request) {
        return save(find(id), request);
    }

    @Transactional
    public MovieTypeResponse delete(long id) {
        MovieType record = find(id);
        record.softDelete();
        return mapper.movieType(repository.saveAndFlush(record));
    }

    private MovieType find(long id) {
        return repository
                .findByCatalogIdAndIsDeletedFalse(id)
                .orElseThrow(
                        () ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Record not found"));
    }

    private MovieTypeResponse save(MovieType record, MovieTypeRequest request) {
        record.setName(request.getName());
        record.setNameKm(request.getName_km());
        record.setDescription(request.getDescription());
        if (request.getSort_order() != null) record.setSortOrder(request.getSort_order());
        if (request.getStatus() != null) record.setStatus(request.getStatus());
        return mapper.movieType(repository.saveAndFlush(record));
    }
}
