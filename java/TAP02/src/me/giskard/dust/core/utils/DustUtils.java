package me.giskard.dust.core.utils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Random;
import java.util.Set;

import me.giskard.dust.api.DustConsts;
import me.giskard.dust.api.DustException;
import me.giskard.dust.api.DustHandle;

@SuppressWarnings({ "unchecked", "rawtypes" })
public class DustUtils implements DustConsts, DustUtilsConsts {
	public static String buildToken(String unit, String name) {
		return unit + DUST_SEP_TOKEN + name;
	}

	public static String[] splitId(String id) {
		if (null == id) {
			return new String[] { null, null };
		}
		String[] ii = id.split("\\$");
		return (1 == ii.length) ? new String[] { null, ii[0] } : ii;
	}

	public static boolean isEmpty(String str) {
		return (null == str) || str.isEmpty();
	}

	public static boolean isEqual(Object o1, Object o2) {
		return (null == o1) ? (null == o2) : (null != o2) && o1.equals(o2);
	}

	public static int safeCompare(Object v1, Object v2) {
		return (null == v1) ? (null == v2) ? 0 : 1 : (null == v2) ? -1 : ((Comparable) v1).compareTo(v2);
	};

	public static String toString(Object ob) {
		return toString(ob, ", ");
	}

	public static String toString(Object ob, String sep) {
		if (null == ob) {
			return "";
		} else if (ob.getClass().isArray()) {
			StringBuilder sb = null;
			for (Object oo : (Object[]) ob) {
				sb = sbAppend(sb, sep, false, oo);
			}
			return (null == sb) ? "" : sb.toString();
		} else if (ob instanceof DustHandle) {
			return ((DustHandle) ob).getId();
		} else {
			return ob.toString();
		}
	}

	public static StringBuilder sbAppend(StringBuilder sb, Object sep, boolean strict, Object... objects) {
		for (Object ob : objects) {
			String str = toString(ob);

			if (strict || (0 < str.length())) {
				if (null == sb) {
					sb = new StringBuilder(str);
				} else {
					if (0 < sb.length()) {
						sb.append(sep);
					}
					sb.append(str);
				}
			}
		}

		return sb;
	}

	public static String getPrefix(String strSrc, String pfSep) {
		int sep = strSrc.lastIndexOf(pfSep);
		return (-1 == sep) ? strSrc : strSrc.substring(0, sep);
	}

	public static String getPostfix(String strSrc, String pfSep) {
		int sep = (null == strSrc) ? -1 : strSrc.lastIndexOf(pfSep);
		return (-1 == sep) ? strSrc : strSrc.substring(sep + pfSep.length());
	}

	public static String cutPostfix(String strSrc, String pfSep) {
		int sep = strSrc.lastIndexOf(pfSep);
		return (-1 == sep) ? strSrc : strSrc.substring(0, sep);
	}

	public static String replacePostfix(String strSrc, String pfSep, String postfix) {
		int sep = strSrc.lastIndexOf(pfSep);
		return strSrc.substring(0, sep + 1) + postfix;
	}

	private static SimpleDateFormat sdfTime = new SimpleDateFormat(DUST_FMT_TIMESTAMP);

	public static String strTime(Date d) {
		synchronized (sdfTime) {
			return sdfTime.format(d);
		}
	}

	public static String strTime() {
		return strTime(new Date());
	}

	public static String logToString(Date date, DustHandle eventId, Object... params) {
		StringBuilder sb = DustUtils.sbAppend(null, ", ", false,
				(null == date) ? DustUtils.strTime() : DustUtils.strTime(date), eventId);
		DustUtils.sbAppend(sb, ", ", false, params);
		return sb.toString();
	}

	public static String getHash2(String str, String sep) {
		int hash = str.hashCode();

		int mask = 255;
		int h1 = hash & mask;
		int h2 = (hash >> 8) & mask;

		return String.format("%02x%s%02x", h1, sep, h2);
	}

	private static final EnumSet<DustAccess> ACCESS_CREATE = EnumSet.of(DustAccess.Set, DustAccess.Insert);

	public static boolean isCreate(DustAccess acc) {
		return ACCESS_CREATE.contains(acc);
	}

	private static final EnumSet<DustAccess> ACCESS_CHANGE = EnumSet.of(DustAccess.Set, DustAccess.Insert,
			DustAccess.Delete, DustAccess.Reset);

	public static boolean isChange(DustAccess acc) {
		return ACCESS_CHANGE.contains(acc);
	}

	public static DustCollType getCollType(Object coll) {
		DustCollType ret = (null == coll) ? DustCollType.One
				: (coll instanceof ArrayList) ? DustCollType.Arr
						: (coll instanceof Map) ? DustCollType.Map : (coll instanceof Set) ? DustCollType.Set : DustCollType.One;

		return ret;
	}

	public static <RetType> RetType simpleGet(Object root, Object... path) {
		Object curr = root;

		for (Object p : path) {
			if (null == curr) {
				break;
			}
			if (p instanceof Integer) {
				int idx = (Integer) p;
				if (curr instanceof List) {
					List l = (List) curr;
					curr = ((0 <= idx) && (idx < l.size())) ? l.get(idx) : null;
				} else if ((0 == idx) && (curr instanceof Set)) {
					Set s = (Set) curr;
					curr = s.isEmpty() ? null : s.iterator().next();
				}
			} else {
				if (p instanceof Enum) {
					p = ((Enum) p).name();
				}

				curr = ((Map) curr).get(p);
			}
		}

		return (RetType) curr;
	}

	public static int indexOf(Object item, Object... options) {
		if ((null != options) && (0 < options.length)) {
			int i = 0;
			for (Object o : options) {
				if (isEqual(item, o)) {
					return i;
				}
				++i;
			}
		}

		return -1;
	}

	public static <RetType> RetType optGet(Object[] arr, int index, RetType value) {
		return ((null != arr) && (index < arr.length)) ? (RetType) arr[index] : value;
	}

	public static <RetType> RetType safeGet(Map m, DustCreator<RetType> creator, Object key, Object... hints) {
		RetType ret = null;

		synchronized (m) {
			ret = (RetType) m.get(key);

			if (null == ret) {
				ret = creator.create(key, hints);
				m.put(key, ret);
				creator.initNew(ret, key, hints);
			}
		}

		return ret;
	}

	public static int safePut(ArrayList arr, int index, Object value, boolean overwrite) {
		int idx;
		int s = arr.size();

		if (KEY_ADD == index) {
			idx = s;
			arr.add(value);
		} else {
			if (index < s) {
				if (overwrite) {
					arr.set(index, value);
				} else {
					arr.add(index, value);
				}
			} else {
				for (idx = s; idx <= index; ++idx) {
					arr.add(null);
				}
				arr.set(index, value);
			}
			idx = index;
		}

		return idx;
	};

	public static <ValType> void visit2(Object val, DustProcessor<ValType, Object> processor, Object key) {
		DustCollType ct = null;

		if (val instanceof Map) {
			val = ((Map) val).entrySet();
			ct = DustCollType.Map;
		}
		if (val instanceof Collection) {
			Collection coll = (Collection) val;
			if (coll.isEmpty()) {
				return;
			}

			if (null == ct) {
				ct = (val instanceof List) ? DustCollType.Arr : DustCollType.Set;
			}
			Object k = -1;

			processor.begin(ct, key, coll.size());
			for (Object lt : coll) {
				if (DustCollType.Map == ct) {
					k = ((Map.Entry) lt).getKey();
					lt =  ((Map.Entry) lt).getValue();
				} else {
					k = (int) k + 1;
				}
				visit2(lt, processor, k);
			}
			processor.end(ct, key);
		} else {
			processor.process((ValType) val, key);
		}
	}

	public static <ValType> void visit(Object val, DustProcessor<ValType, Object> processor) {
		if (val instanceof Map) {
			val = ((Map) val).values();
		}
		if (val instanceof Collection) {
			Collection coll = (Collection) val;
			if (coll.isEmpty()) {
				return;
			}
			processor.begin();
			for (Object lt : coll) {
				processor.process((ValType) lt);
			}
			processor.end();
		} else {
			processor.process((ValType) val);
		}
	}

	public static Object copy(Object from, boolean deep) {
		Object ret = from;

		if (deep) {
			try {
				if (from instanceof Collection) {
					ret = (Collection) from.getClass().getDeclaredConstructor().newInstance();
					for (Object o : (Collection) from) {
						((Collection) ret).add(copy(o, deep));
					}
				} else if (from instanceof Map) {
					ret = (Map) from.getClass().getDeclaredConstructor().newInstance();
					for (Object o : ((Map) from).entrySet()) {
						Map.Entry e = (Entry) o;
						((Map) ret).put(e.getKey(), copy(e.getValue(), deep));
					}
				}
			} catch (Throwable e) {
				DustException.wrap(e, "In deep copy");
			}
		}

		return ret;
	}

	private static final Random RND = new Random(System.currentTimeMillis());

	public static String getNewId(int bytes) {
		byte[] rb = new byte[bytes];
		RND.nextBytes(rb);

		StringBuilder sb = new StringBuilder(2 * bytes);
		for (byte b : rb) {
			sb.append(Character.forDigit((b >> 4) & 0xF, 16));
			sb.append(Character.forDigit((b & 0xF), 16));
		}

		return sb.toString();
	}

	public static String getNewId(Collection coll, int bytes) {
		String id;

		do {
			id = getNewId(bytes);
		} while (coll.contains(id));

		return id;
	}

}
