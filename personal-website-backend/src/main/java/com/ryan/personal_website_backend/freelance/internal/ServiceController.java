package com.ryan.personal_website_backend.freelance.internal;

import com.ryan.personal_website_backend.identity.StudentDirectory;
import com.ryan.personal_website_backend.identity.StudentRef;
import com.ryan.personal_website_backend.shared.PageResponse;
import com.ryan.personal_website_backend.shared.RateLimit;
import com.ryan.personal_website_backend.shared.RateLimitTier;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
class ServiceController {

    private final PriceList prices;
    private final Catalogue catalogue;
    private final ServiceRequests requests;
    private final Projects projects;
    private final ProjectChanges changes;
    private final ProjectUpdates updates;
    private final StudentDirectory students;

    @GetMapping("/services")
    CatalogueView offers() {
        return new CatalogueView(prices.offers(), catalogue.active());
    }

    /** Needs an account, so that nobody loses the way back to their project. */
    @PostMapping(path = "/services/requests", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @RateLimit(RateLimitTier.STRICT)
    RequestReceipt send(@RequestParam ServiceKind service,
                        @RequestParam(required = false) UUID packageId,
                        @RequestParam(required = false) String plan,
                        @RequestParam(required = false) Set<String> extras,
                        @RequestParam String fullName,
                        @RequestParam String phone,
                        @RequestParam String email,
                        @RequestParam String description,
                        @RequestParam(required = false) String sampleUrl,
                        @RequestParam(required = false) List<MultipartFile> files,
                        Authentication who) {
        return requests.send(new RequestForm(studentId(who), packageId, service, plan, extras == null ? Set.of() : extras, fullName, phone, email,
                description, sampleUrl, files == null ? List.of() : files));
    }

    // ------------------------------------------------------------ the client's project page: whoever has the link

    /** The signed-in client's own projects. */
    @GetMapping("/services/mine")
    List<MyProject> mine(Authentication who) {
        UUID student = studentId(who);
        return student == null ? List.of() : projects.mine(student);
    }

    @GetMapping("/services/requests/{id}")
    ProjectView project(@PathVariable UUID id) {
        return projects.project(id);
    }

    @PostMapping(path = "/services/requests/{id}/messages", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RateLimit(RateLimitTier.STRICT)
    ProjectView write(@PathVariable UUID id, @RequestParam(required = false) String body, @RequestParam(defaultValue = "false") boolean problem,
                      @RequestParam(required = false) List<MultipartFile> files) {
        return projects.write(id, body, problem, files == null ? List.of() : files);
    }

    @PostMapping("/services/requests/{id}/agree")
    @RateLimit(RateLimitTier.STRICT)
    ProjectView agree(@PathVariable UUID id) {
        return projects.agree(id);
    }

    /** What the ticked things would cost, before sending them. */
    @PostMapping("/services/requests/{id}/changes/preview")
    @RateLimit(RateLimitTier.RELAXED)
    ChangePreview previewChange(@PathVariable UUID id, @Valid @RequestBody ChangeRequest request) {
        return changes.preview(id, request);
    }

    @PostMapping("/services/requests/{id}/changes")
    @RateLimit(RateLimitTier.STRICT)
    ProjectView askForChange(@PathVariable UUID id, @Valid @RequestBody ChangeRequest request) {
        changes.ask(id, request);
        return projects.project(id);
    }

    @PostMapping("/services/requests/{id}/changes/{changeId}/answer")
    @RateLimit(RateLimitTier.STRICT)
    ProjectView answerChange(@PathVariable UUID id, @PathVariable UUID changeId, @RequestBody ChangeAnswer answer) {
        changes.answer(id, changeId, answer.accept());
        return projects.project(id);
    }

    @GetMapping("/services/requests/{id}/messages/{messageId}/files/{index}")
    ResponseEntity<Resource> messageFile(@PathVariable UUID id, @PathVariable UUID messageId, @PathVariable int index) {
        return projects.file(id, messageId, index);
    }

    // ------------------------------------------------------------ admin

    @GetMapping("/admin/service-requests")
    PageResponse<AdminRequestView> list(@RequestParam(required = false) RequestStatus status, @RequestParam(defaultValue = "0") int page) {
        return requests.list(status, page);
    }

    @GetMapping("/admin/service-requests/{id}")
    AdminRequestView get(@PathVariable UUID id) {
        return requests.get(id);
    }

    @PutMapping("/admin/service-requests/{id}")
    AdminRequestView update(@PathVariable UUID id, @Valid @RequestBody RequestUpdate update) {
        return requests.update(id, update);
    }

    @DeleteMapping("/admin/service-requests/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id) {
        requests.delete(id);
    }

    @GetMapping("/admin/service-requests/{id}/files/{index}")
    ResponseEntity<Resource> file(@PathVariable UUID id, @PathVariable int index) {
        return requests.file(id, index);
    }

    @GetMapping("/admin/service-requests/waiting")
    Map<String, Long> waiting() {
        return Map.of("count", requests.waiting());
    }

    @GetMapping("/admin/service-requests/{id}/messages")
    List<MessageView> messages(@PathVariable UUID id) {
        return projects.messages(id);
    }

    @PostMapping(path = "/admin/service-requests/{id}/messages", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    List<MessageView> reply(@PathVariable UUID id, @RequestParam(required = false) String body, @RequestParam(required = false) List<MultipartFile> files) {
        return projects.reply(id, body, files == null ? List.of() : files);
    }

    @PostMapping("/admin/service-requests/{id}/messages/answered")
    List<MessageView> noAnswerNeeded(@PathVariable UUID id) {
        return projects.noAnswerNeeded(id);
    }

    @GetMapping("/admin/service-requests/{id}/updates")
    List<UpdateView> updates(@PathVariable UUID id) {
        return updates.list(id);
    }

    @PostMapping("/admin/service-requests/{id}/updates")
    List<UpdateView> addUpdate(@PathVariable UUID id, @Valid @RequestBody UpdateText update) {
        return updates.add(id, update);
    }

    @PutMapping("/admin/service-requests/{id}/updates/{updateId}")
    List<UpdateView> editUpdate(@PathVariable UUID id, @PathVariable UUID updateId, @Valid @RequestBody UpdateText update) {
        return updates.edit(id, updateId, update);
    }

    @DeleteMapping("/admin/service-requests/{id}/updates/{updateId}")
    List<UpdateView> deleteUpdate(@PathVariable UUID id, @PathVariable UUID updateId) {
        return updates.delete(id, updateId);
    }

    @GetMapping("/admin/service-requests/{id}/changes")
    List<ChangeView> changes(@PathVariable UUID id) {
        return changes.list(id);
    }

    @PostMapping("/admin/service-requests/{id}/offers")
    List<ChangeView> offer(@PathVariable UUID id, @Valid @RequestBody OfferRequest request) {
        changes.offer(id, request);
        return changes.list(id);
    }

    @PostMapping("/admin/service-offers")
    Map<String, Integer> offerToEveryone(@Valid @RequestBody OfferRequest request) {
        return Map.of("clients", changes.offerToEveryone(request));
    }

    @PostMapping("/admin/service-requests/{id}/changes/{changeId}/price")
    List<ChangeView> priceChange(@PathVariable UUID id, @PathVariable UUID changeId, @Valid @RequestBody OfferRequest request) {
        changes.price(id, changeId, request);
        return changes.list(id);
    }

    @PostMapping("/admin/service-requests/{id}/changes/{changeId}/status")
    List<ChangeView> moveChange(@PathVariable UUID id, @PathVariable UUID changeId, @Valid @RequestBody ChangeMove move) {
        changes.move(id, changeId, move.status());
        return changes.list(id);
    }

    @GetMapping("/admin/service-packages")
    List<ServicePackage> packages() {
        return catalogue.all();
    }

    @PostMapping("/admin/service-packages")
    List<ServicePackage> addPackage(@Valid @RequestBody ServicePackage request) {
        return catalogue.save(null, request);
    }

    @PutMapping("/admin/service-packages/{id}")
    List<ServicePackage> updatePackage(@PathVariable UUID id, @Valid @RequestBody ServicePackage request) {
        return catalogue.save(id, request);
    }

    @PutMapping("/admin/service-packages/order")
    List<ServicePackage> orderPackages(@RequestBody List<UUID> ids) {
        return catalogue.order(ids);
    }

    @DeleteMapping("/admin/service-packages/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deletePackage(@PathVariable UUID id) {
        catalogue.delete(id);
    }

    @PostMapping("/admin/service-extras")
    AdminPrices addExtra(@Valid @RequestBody Extra request) {
        return prices.add(request);
    }

    @GetMapping("/admin/service-prices")
    AdminPrices prices() {
        return prices.admin();
    }

    @PutMapping("/admin/service-prices")
    AdminPrices updatePrices(@Valid @RequestBody AdminPrices request) {
        return prices.update(request);
    }

    private UUID studentId(Authentication who) {
        return who == null || who instanceof AnonymousAuthenticationToken ? null
                : students.findByEmail(who.getName()).map(StudentRef::id).orElse(null);
    }
}
