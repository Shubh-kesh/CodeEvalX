package com.codeevalx.common.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codeevalx.common.web.RequestId;
import com.jayway.jsonpath.JsonPath;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Proves the error contract for every failure mode without adding a demo endpoint to production
 * code: {@link TestController} exists only in test sources.
 */
@WebMvcTest(controllers = GlobalExceptionHandlerTest.TestController.class)
@Import(GlobalExceptionHandlerTest.TestController.class)
class GlobalExceptionHandlerTest {

  @Autowired private MockMvc mockMvc;

  @Test
  void validationFailureReturns400WithFieldErrors() throws Exception {
    mockMvc
        .perform(
            post("/test/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
        .andExpect(jsonPath("$.path").value("/test/validate"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty())
        .andExpect(jsonPath("$.requestId").isNotEmpty())
        .andExpect(jsonPath("$.fieldErrors", hasSize(1)))
        .andExpect(jsonPath("$.fieldErrors[0].field").value("title"))
        .andExpect(jsonPath("$.fieldErrors[0].message").value("must not be blank"));
  }

  @Test
  void malformedJsonReturns400BadRequest() throws Exception {
    mockMvc
        .perform(
            post("/test/validate").contentType(MediaType.APPLICATION_JSON).content("{ not-json"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
        .andExpect(jsonPath("$.message").value("Request body is missing or malformed"));
  }

  @Test
  void notFoundExceptionReturns404Envelope() throws Exception {
    mockMvc
        .perform(get("/test/not-found"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.code").value("NOT_FOUND"))
        .andExpect(jsonPath("$.message").value("Problem 99 not found"))
        .andExpect(jsonPath("$.path").value("/test/not-found"))
        .andExpect(jsonPath("$.fieldErrors").doesNotExist());
  }

  @Test
  void conflictExceptionReturns409Envelope() throws Exception {
    mockMvc
        .perform(get("/test/conflict"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("CONFLICT"))
        .andExpect(jsonPath("$.message").value("Email already registered"));
  }

  @Test
  void badRequestExceptionReturns400Envelope() throws Exception {
    mockMvc
        .perform(get("/test/bad-request"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
        .andExpect(jsonPath("$.message").value("Sort field is not allowed"));
  }

  @Test
  void unexpectedExceptionReturns500WithoutLeakingDetails() throws Exception {
    mockMvc
        .perform(get("/test/crash"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
        .andExpect(jsonPath("$.message").value("Internal server error"))
        .andExpect(jsonPath("$.message", not(containsString("secret"))))
        .andExpect(jsonPath("$.path").value("/test/crash"));
  }

  @Test
  void unknownRouteReturns404Envelope() throws Exception {
    mockMvc
        .perform(get("/test/does-not-exist"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"))
        .andExpect(jsonPath("$.path").value("/test/does-not-exist"));
  }

  @Test
  void validRequestIdIsEchoedInHeaderAndErrorBody() throws Exception {
    String clientId = "client-req-12345";

    mockMvc
        .perform(get("/test/not-found").header(RequestId.HEADER, clientId))
        .andExpect(header().string(RequestId.HEADER, clientId))
        .andExpect(jsonPath("$.requestId").value(clientId));
  }

  @Test
  void unsafeRequestIdIsReplacedAndStillReturned() throws Exception {
    mockMvc
        .perform(get("/test/not-found").header(RequestId.HEADER, "bad id!"))
        .andExpect(header().string(RequestId.HEADER, not("bad id!")))
        .andExpect(jsonPath("$.requestId").isNotEmpty());
  }

  @Test
  void missingRequestIdIsGeneratedAndMatchesHeader() throws Exception {
    var result =
        mockMvc
            .perform(get("/test/not-found"))
            .andExpect(header().exists(RequestId.HEADER))
            .andExpect(jsonPath("$.requestId").isNotEmpty())
            .andReturn();

    String headerId = result.getResponse().getHeader(RequestId.HEADER);
    String bodyId = JsonPath.read(result.getResponse().getContentAsString(), "$.requestId");

    assertThat(headerId).isNotBlank().isEqualTo(bodyId);
  }

  /** Exists only for these tests; never registered in the real application. */
  @RestController
  @RequestMapping("/test")
  static class TestController {

    record EchoRequest(@NotBlank(message = "must not be blank") String title) {}

    @GetMapping("/not-found")
    void notFound() {
      throw new NotFoundException("Problem 99 not found");
    }

    @GetMapping("/conflict")
    void conflict() {
      throw new ConflictException("Email already registered");
    }

    @GetMapping("/bad-request")
    void badRequest() {
      throw new BadRequestException("Sort field is not allowed");
    }

    @GetMapping("/crash")
    void crash() {
      throw new IllegalStateException("secret database password leaked in message");
    }

    @PostMapping("/validate")
    void validate(@Valid @RequestBody EchoRequest body) {}
  }
}
