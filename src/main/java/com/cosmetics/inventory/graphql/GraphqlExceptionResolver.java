package com.cosmetics.inventory.graphql;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;

import graphql.schema.DataFetchingEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.NoSuchElementException;
import org.springframework.security.access.AccessDeniedException;

@Component
public class GraphqlExceptionResolver extends DataFetcherExceptionResolverAdapter {
	private static final Logger log = LoggerFactory.getLogger(GraphqlExceptionResolver.class);

	@Override
	protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env) {
		Throwable root = ex;
		while (root.getCause() != null && root.getCause() != root) {
			root = root.getCause();
		}

		if (root instanceof IllegalArgumentException) {
			return GraphqlErrorBuilder.newError(env)
					.message(root.getMessage())
					.errorType(ErrorType.BAD_REQUEST)
					.build();
		}

		if (root instanceof IllegalStateException) {
			return GraphqlErrorBuilder.newError(env)
					.message(root.getMessage())
					.errorType(ErrorType.BAD_REQUEST)
					.build();
		}

		if (root instanceof NoSuchElementException) {
			return GraphqlErrorBuilder.newError(env)
					.message("Not found")
					.errorType(ErrorType.NOT_FOUND)
					.build();
		}

		if (root instanceof AccessDeniedException) {
			return GraphqlErrorBuilder.newError(env)
					.message("Forbidden")
					.errorType(ErrorType.FORBIDDEN)
					.build();
		}

		log.error("Unhandled GraphQL error at {}: {}", env.getExecutionStepInfo() != null ? env.getExecutionStepInfo().getPath() : "?", root.toString(), root);
		return null;
	}
}
