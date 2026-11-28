package ru.mirea.blood.error;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.*;
@RestControllerAdvice
public class GlobalExceptionHandler {
	record ErrorBody(Instant timestamp, int status, String error, String message, String correlationId) {
	}
	private ErrorBody body(HttpStatus s, String m, HttpServletRequest r) {
		return new ErrorBody(Instant.now(), s.value(), s.getReasonPhrase(), m, r.getHeader("X-Correlation-ID"));
	}
	@ExceptionHandler(ApiException.class)
	ResponseEntity<ErrorBody> api(ApiException e, HttpServletRequest r) {
		return ResponseEntity.status(e.getStatus()).body(body(e.getStatus(), e.getMessage(), r));
	}
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ErrorBody> validation(MethodArgumentNotValidException e, HttpServletRequest r) {
		String m = e.getBindingResult().getFieldErrors().stream().findFirst()
				.map(x -> x.getField() + ": " + x.getDefaultMessage()).orElse("Неверные данные");
		return ResponseEntity.badRequest().body(body(HttpStatus.BAD_REQUEST, m, r));
	}
	@ExceptionHandler(ConstraintViolationException.class)
	ResponseEntity<ErrorBody> constraint(ConstraintViolationException e, HttpServletRequest r) {
		return ResponseEntity.badRequest().body(body(HttpStatus.BAD_REQUEST, e.getMessage(), r));
	}
	@ExceptionHandler(ObjectOptimisticLockingFailureException.class)
	ResponseEntity<ErrorBody> conflict(Exception e, HttpServletRequest r) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
				.body(body(HttpStatus.CONFLICT, "Запись была изменена другим пользователем", r));
	}
	@ExceptionHandler(DataIntegrityViolationException.class)
	ResponseEntity<ErrorBody> integrity(DataIntegrityViolationException e, HttpServletRequest r) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
				.body(body(HttpStatus.CONFLICT, "Нарушено ограничение целостности данных", r));
	}
	@ExceptionHandler(AuthenticationException.class)
	ResponseEntity<ErrorBody> auth(AuthenticationException e, HttpServletRequest r) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
				.body(body(HttpStatus.UNAUTHORIZED, "Требуется авторизация", r));
	}
	@ExceptionHandler(AccessDeniedException.class)
	ResponseEntity<ErrorBody> denied(AccessDeniedException e, HttpServletRequest r) {
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body(HttpStatus.FORBIDDEN, "Недостаточно прав", r));
	}
	@ExceptionHandler(Exception.class)
	ResponseEntity<ErrorBody> other(Exception e, HttpServletRequest r) {
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(body(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера", r));
	}
}
