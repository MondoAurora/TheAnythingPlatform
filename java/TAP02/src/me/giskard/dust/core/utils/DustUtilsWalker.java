package me.giskard.dust.core.utils;

import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Stack;

import me.giskard.dust.api.DustAgent;
import me.giskard.dust.core.utils.DustUtilsConsts.DustCollType;

@SuppressWarnings({ "unchecked", "rawtypes" })

public class DustUtilsWalker implements DustUtilsConsts {
	class Context {
		final DustAgent proc;

		Iterator it;
		DustCollType collType;
		Object key;
		Object val;

		Context(DustAgent proc, Iterator it, DustCollType collType) {
			this.proc = proc;
			this.it = it;
			this.collType = collType;
			set(-1, null);
		}

		Context(DustAgent proc, Object key, Object val) {
			this.proc = proc;
			this.key = key;
			this.val = val;
		}

		void set(Object key, Object val) {
			this.key = key;
			this.val = val;
		}

		public DustCollType getCollType() {
			return collType;
		}

		public <RetType> RetType getKey() {
			return (RetType) key;
		}

		public <RetType> RetType getVal() {
			return (RetType) val;
		}

		boolean step() throws Exception {
			if (it.hasNext()) {
				val = it.next();
				switch (collType) {
				case Arr:
					key = (int) key + 1;
					break;
				case Map:
					key = ((Map.Entry) val).getKey();
					val = ((Map.Entry) val).getValue();
					break;
				default:
					break;
				}
				return true;
			}
			return false;
		}
	}

	Stack<Context> stack = new Stack<Context>();

	Context ctx;

	public DustUtilsWalker(Object root, DustAgent proc) {
		ctx = new Context(proc, null, root);
	}

	protected Context optEnter(Object val, DustAgent proc) {
		Iterator it = null;
		DustCollType ct = null;

		if (val instanceof Map) {
			it = ((Map) val).entrySet().iterator();
			ct = DustCollType.Map;
		} else if (val instanceof List) {
			it = ((List) val).iterator();
			ct = DustCollType.Arr;
		} else if (val instanceof Collection) {
			it = ((Collection) val).iterator();
			ct = DustCollType.Set;
		}
		
		return (null == it) ? null : new Context(proc, it, ct);
	}

	public boolean step() throws Exception {
		if (ctx.step()) {
			
			ctx.proc.process();
			
			Context down = optEnter(ctx, ctx.proc);
			if ( null != down ) {
				stack.push(ctx);
				ctx = down;
				ctx.proc.begin();
			}

			return true;
		} else {
			if ( !stack.isEmpty() ) {
				ctx.proc.end(true);
				ctx = stack.pop();
			}
		}

		return false;
	}

}
