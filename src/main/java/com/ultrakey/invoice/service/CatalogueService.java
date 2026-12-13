package com.ultrakey.invoice.service;

import com.ultrakey.invoice.entity.CatalogueItem;
import com.ultrakey.invoice.repository.CatalogueItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CatalogueService {

    private final CatalogueItemRepository repository;

    public List<CatalogueItem> search(String q) {
        return repository.search(q == null ? "" : q.trim());
    }

    public CatalogueItem find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Item not found"));
    }

    @Transactional
    public void create(CatalogueItem item) {
        item.setId(null);
        item.setActive(true);
        repository.save(item);
    }

    @Transactional
    public void update(Long id, CatalogueItem input) {
        CatalogueItem item = find(id);
        item.setName(input.getName());
        item.setDescription(input.getDescription());
        item.setItemType(input.getItemType());
        item.setUnit(input.getUnit());
        item.setRate(input.getRate());
        item.setTaxable(input.isTaxable());
    }

    @Transactional
    public void toggle(Long id) {
        CatalogueItem item = find(id);
        item.setActive(!item.isActive());
    }
}
