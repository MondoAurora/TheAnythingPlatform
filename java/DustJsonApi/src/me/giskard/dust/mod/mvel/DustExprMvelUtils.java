package me.giskard.dust.mod.mvel;

import java.io.File;
import java.io.OutputStream;
import java.util.Map;

import org.mvel2.MVEL;
import org.mvel2.templates.CompiledTemplate;
import org.mvel2.templates.TemplateCompiler;
import org.mvel2.templates.TemplateRuntime;

@SuppressWarnings({ "unchecked", "rawtypes" })
public class DustExprMvelUtils implements DustExprMvelConsts {

	public static <RetType> RetType eval(String str, Object ctx, Map data, RetType defRet) {
		RetType ret = defRet;
		try {
			ret = (RetType) MVEL.eval(str, ctx, data);
			defRet = ret;
		} catch (Throwable e) {
			ret = defRet;
//			DustException.swallow(e, "expr eval", str, data);
		}
		return ret;
	}

	public static Object compile(String expr) {
		return MVEL.compileExpression(expr);
	}

	public static <RetType> RetType evalCompiled(Object o, Object ctx) {
		return (RetType) ((ctx instanceof Map) ? MVEL.executeExpression(o, null, (Map) ctx)
				: MVEL.executeExpression(o, ctx));
	}

	public static <RetType> RetType evalCompiled(Object o, Object ctx, Map data) {
		return (RetType) MVEL.executeExpression(o, ctx, data);
	}

	public static void writeTemplate(String template, Map<String, Object> params, OutputStream os) throws Exception {

		CompiledTemplate compiled = TemplateCompiler.compileTemplate(new File(template));
		TemplateRuntime.execute(compiled, ( Map<String, Object>) params, os);

		os.flush();
	}

}
