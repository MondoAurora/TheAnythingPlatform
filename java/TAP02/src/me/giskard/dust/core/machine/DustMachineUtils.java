package me.giskard.dust.core.machine;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.TreeSet;

import gen.handles.giskard_me.DustGenHandles_dust_1;
import me.giskard.dust.api.Dust;
import me.giskard.dust.api.DustException;
import me.giskard.dust.api.DustHandle;

//@SuppressWarnings({ "unchecked" })
@SuppressWarnings({ "unchecked", "rawtypes" })
public class DustMachineUtils implements DustMachineConsts, DustGenHandles_dust_1 {

	public static Integer getUnitSize(DustHandle unit) {
		return Dust.access(DustAccess.Peek, 0, unit, HANDLE_DUST_ATT_UNIT_OBJECTS, KEY_SIZE);
	}

	public static Iterable<DustHandle> getUnitMembers(DustHandle unit) {
		Map<String, DustHandle> m = Dust.access(DustAccess.Peek, Collections.EMPTY_MAP, unit, HANDLE_DUST_ATT_UNIT_HANDLES);
		return m.values();
	}

	public static Iterable<DustHandle> getUnitMembers(DustHandle unit, Collection<DustHandle> ret) {
		Map<String, DustHandle> m = Dust.access(DustAccess.Peek, Collections.EMPTY_MAP, unit, HANDLE_DUST_ATT_UNIT_HANDLES);

		if ( null == ret ) {
			ret = new TreeSet<DustHandle>(m.values());
		} else {
			ret.clear();
			ret.addAll(m.values());
		}
		return ret;
	}

	public static Iterable<String> getAttNames(DustHandle ob) {
		Iterable<String> ret = Dust.access(DustAccess.Peek, Collections.EMPTY_LIST, ob, KEY_MAP_KEYS);
		return ret;
	}

	// new variant
	public static Iterable<DustHandle> getAttHandles(DustHandle ob) {
		Iterable<DustHandle> ret = Dust.access(DustAccess.Peek, Collections.EMPTY_LIST, ob, KEY_MAP_KEYS);
		return ret;
	}

//	public static void loadData(DustHandle target, DustHandle from, Iterable<DustHandle> atts) {
//		loadData(DustMachineAgent.resolveHandle((DustMachineHandle) target),
//				DustMachineAgent.resolveHandle((DustMachineHandle) from), atts);
//	}
//
//	public static void loadData(DustMachineIdea target, DustMachineIdea from) {
//		loadData(target, from, null);
//	}

	public static void loadData(DustMachineIdea target, DustMachineIdea from, Iterable<? extends DustHandle> atts) {
		if ( null == atts ) {
			atts = from.content.keySet();
		}

		Map mFrom = from.content;
		Map mTarget = target.content;

		for (DustHandle a : atts) {
			mTarget.put(a, copy(mFrom.get(a)));
		}
	}

	public static Object copy(Object from) {
		Object ret = from;

		try {
			if ( from instanceof Collection ) {
				ret = (Collection) from.getClass().getDeclaredConstructor().newInstance();
				for (Object o : (Collection) from) {
					((Collection) ret).add(copy(o));
				}
			} else if ( from instanceof Map ) {
				ret = (Map) from.getClass().getDeclaredConstructor().newInstance();
				for (Object o : ((Map) from).entrySet()) {
					Map.Entry e = (Entry) o;
					((Map) ret).put(e.getKey(), copy(e.getValue()));
				}
			}
		} catch (Throwable e) {
			DustException.wrap(e, "In deep copy");
		}

		return ret;
	}

	public static Map getValues(DustHandle from, Map target, boolean cutPrefix, String... atts) {
		if ( null == target ) {
			target = new HashMap();
		} else {
			target.clear();
		}

		if ( null != atts ) {
			Map mFrom = DustMachineAgentCtx.resolveHandle((DustMachineHandle) from, false).content;

			if ( 0 == atts.length ) {
				for (DustHandle a : getAttHandles(from)) {
					String k = a.getId();

					if ( cutPrefix ) {
						k = k.substring(k.indexOf(DUST_SEP_TOKEN) + 1);
					}
					target.put(k, mFrom.get(a));
				}
			} else {
				for (String a : atts) {
					String k = cutPrefix ? a.substring(a.indexOf(DUST_SEP_TOKEN) + 1) : a;
					target.put(k, mFrom.get(a));
				}
			}
		}

		return target;
	}

}
