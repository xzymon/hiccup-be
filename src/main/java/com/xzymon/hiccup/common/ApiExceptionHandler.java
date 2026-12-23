package com.xzymon.hiccup.common;

import java.util.List;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Wszystkie błędy w formacie Problem Details; walidacja dodatkowo z listą {@code errors}. */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	private static final String VALIDATION_FAILED = "Niepoprawne dane w żądaniu.";

	record FieldProblem(String field, String message) {
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<FieldProblem> errors = ex.getBindingResult().getAllErrors().stream()
				.map(e -> new FieldProblem(e instanceof FieldError f ? f.getField() : e.getObjectName(),
						e.getDefaultMessage()))
				.toList();
		return handleExceptionInternal(ex, validationProblem(errors), headers, status, request);
	}

	/** Walidacja parametrów metod (interfejsy z generatora mają {@code @Validated}). */
	@ExceptionHandler
	ResponseEntity<Object> handleConstraintViolation(ConstraintViolationException ex, WebRequest request) {
		if (ex.getConstraintViolations().stream().anyMatch(ApiExceptionHandler::concernsReturnValue)) {
			// odpowiedź niezgodna z kontraktem to błąd serwera, a nie klienta
			logger.error("Odpowiedź niezgodna z kontraktem API", ex);
			return handleExceptionInternal(ex, ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR),
					new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
		}
		List<FieldProblem> errors = ex.getConstraintViolations().stream()
				.map(v -> new FieldProblem(fieldName(v.getPropertyPath()), v.getMessage()))
				.toList();
		return handleExceptionInternal(ex, validationProblem(errors), new HttpHeaders(), HttpStatus.BAD_REQUEST,
				request);
	}

	private static ProblemDetail validationProblem(List<FieldProblem> errors) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, VALIDATION_FAILED);
		problem.setProperty("errors", errors);
		return problem;
	}

	private static boolean concernsReturnValue(ConstraintViolation<?> violation) {
		for (Path.Node node : violation.getPropertyPath()) {
			if (node.getKind() == ElementKind.RETURN_VALUE) {
				return true;
			}
		}
		return false;
	}

	/** Ścieżka bez nazwy metody: {@code getConfusions.limit} → {@code limit}. */
	private static String fieldName(Path path) {
		String full = path.toString();
		return full.substring(full.indexOf('.') + 1);
	}

}
