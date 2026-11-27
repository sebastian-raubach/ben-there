package baz.raubach.benthere.jooq;

import org.jooq.*;
import org.jooq.impl.*;

import java.util.*;

import static org.jooq.impl.SQLDataType.VARCHAR;

public class BTDSL
{
	public static Field<String> jsonSearch(String searchValue, Field<?> field)
	{
		return CustomField.of("json_search", VARCHAR, ctx -> ctx.visit(DSL.field("json_search(lower({0}), 'one', CONCAT('%', lower({1}), '%'))", String.class, field, searchValue)));
	}

	public static Condition jsonContains(String searchValue, Field<?> field)
	{
		String jsonCandidate = toJsonString(searchValue);
		return DSL.condition(
				"json_contains(lower({0}), lower({1}))",
				field,
				DSL.val(jsonCandidate)
		);
	}

	public static Field<String> jsonExtract(String fieldKey, Field<?> field)
	{
		return CustomField.of("json_extract", VARCHAR, ctx -> ctx.visit(DSL.field("json_unquote(json_extract({0}, CONCAT('$.', {1})))", String.class, field, fieldKey)));
	}

	public static Field<String> concatWS(String separator, Field<?>... fields)
	{
		return CustomField.of("concat_ws", VARCHAR, ctx -> {
			String template = "concat_ws({0}";

			int counter = 1;
			for (Field<?> ignored : fields)
				template += ", {" + counter++ + "}";
			template += ")";

			List<Object> params = new ArrayList<>();
			params.add(separator);
			params.addAll(Arrays.asList(fields));

			ctx.visit(DSL.field(template, String.class, params.toArray(new Object[0])));
		});
	}

	private static String toJsonString(String value)
	{
		String escaped = value
				.replace("\\", "\\\\")
				.replace("\"", "\\\"");
		return "\"" + escaped + "\"";
	}
}