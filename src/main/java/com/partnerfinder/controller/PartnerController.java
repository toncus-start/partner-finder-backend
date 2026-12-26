package com.partnerfinder.controller;

import com.partnerfinder.dto.PageResponse;
import com.partnerfinder.dto.PartnerDTO;
import com.partnerfinder.entity.GenderFilter;
import com.partnerfinder.entity.SearchBy;
import com.partnerfinder.entity.SearchMode;
import com.partnerfinder.service.PartnerService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/partners")
public class PartnerController {

    private final PartnerService partnerService;

    public PartnerController(PartnerService partnerService) {
        this.partnerService = partnerService;
    }

    /**
     * GET /api/partners/search
     *   ?name=ani&mode=PATTERN&searchBy=NAME
     *   &gender=FEMALE&country=India&state=Tamil+Nadu
     *   &minAge=25&maxAge=40&interests=music,travel
     *   &page=0&size=20
     *
     * All parameters are optional. With no filters at all, returns the
     * full directory paginated. Requires authentication.
     *
     *   - name / mode / searchBy : text search (searchBy NAME/EMAIL/PRIVATE_NO)
     *   - gender                 : MALE / FEMALE / UNKNOWN
     *   - country, state         : exact geographic filters
     *   - minAge, maxAge         : inclusive age range
     *   - interests              : comma-separated keywords; a partner matches if it
     *                              has ANY of them (case-insensitive substring match)
     */
    @GetMapping("/search")
    public ResponseEntity<PageResponse<PartnerDTO>> search(
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "mode", required = false) String mode,
            @RequestParam(value = "searchBy", required = false) String searchBy,
            @RequestParam(value = "gender", required = false) String gender,
            @RequestParam(value = "country", required = false) String country,
            @RequestParam(value = "state", required = false) String state,
            @RequestParam(value = "minAge", required = false) Integer minAge,
            @RequestParam(value = "maxAge", required = false) Integer maxAge,
            @RequestParam(value = "interests", required = false) String interests,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        return ResponseEntity.ok(partnerService.search(
                name,
                SearchMode.from(mode),
                SearchBy.from(searchBy),
                GenderFilter.from(gender),
                country,
                state,
                minAge,
                maxAge,
                interests,
                page,
                size));
    }

    /** Distinct, sorted list of countries present in the partners table. */
    @GetMapping("/countries")
    public ResponseEntity<List<String>> countries() {
        return ResponseEntity.ok(partnerService.findDistinctCountries());
    }

    /** Distinct, sorted list of states for a given country. */
    @GetMapping("/states")
    public ResponseEntity<List<String>> states(@RequestParam("country") String country) {
        return ResponseEntity.ok(partnerService.findDistinctStates(country));
    }

    /** Distinct, sorted list of ages present in the partners table (for range picker UI). */
    @GetMapping("/ages")
    public ResponseEntity<List<Integer>> ages() {
        return ResponseEntity.ok(partnerService.findDistinctAges());
    }

    /** Distinct, sorted list of interest tags present in the partners table. */
    @GetMapping("/interests")
    public ResponseEntity<List<String>> interests() {
        return ResponseEntity.ok(partnerService.findDistinctInterests());
    }
}