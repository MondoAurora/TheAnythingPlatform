package me.giskard.dust.api;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;

import gen.boot.DustGenBootConsts;
//import me.giskard.dust.core.machine.DustMachineBoot;
import me.giskard.dust.core.utils.DustUtils;

@SuppressWarnings({ "unchecked", "rawtypes" })
public class Dust implements DustConsts, DustGenBootConsts {

	private static DustMachine MACHINE;

	public static class Log {
		static final Object[] NO_PARAMS = new Object[] {};

		Date date;
		DustHandle eventId;
		Object[] params;

		Log(DustHandle eventId, Object[] params) {
			date = new Date();
			this.eventId = eventId;
			this.params = ((null == params) || (0 == params.length)) ? NO_PARAMS : Arrays.copyOf(params, params.length);
		}

		@Override
		public String toString() {
			return toString(date, eventId, params);
		}

		public static String toString(DustHandle eventId, Object... params) {
			return toString(new Date(), eventId, params);
		}

		public static String toString(Date date, DustHandle eventId, Object... params) {
			StringBuilder sb = DustUtils.sbAppend(null, ", ", false, (null == date) ? DustUtils.strTime() : DustUtils.strTime(date), eventId);
			DustUtils.sbAppend(sb, ", ", false, params);
			return sb.toString();
		}
	}

	private static ArrayList<Log> BOOT_LOG = new ArrayList<>();

	public static DustHandle getHandle(String id) {
		return MACHINE.getHandle(id, null);
	}

	public static DustHandle getHandle(String id, DustHandle type) {
		return MACHINE.getHandle(id, type);
	}

	public static <RetType> RetType access(DustAccess access, Object val, Object root, Object... path) {
		return MACHINE.access(access, val, root, path);
	}

	public static void log(DustHandle eventId, Object... params) {
		if (null == MACHINE) {
			Log bl = new Log(eventId, params);
			BOOT_LOG.add(bl);
//			System.out.println(bl);
		} else {
			MACHINE.log(null, eventId, params);
		}
//		StringBuilder sb = DustUtils.sbAppend(null, ", ", false, DustUtils.strTime(), eventId);
//		DustUtils.sbAppend(sb, ", ", false, params);
//		System.out.println(sb);
	}

	public static void main(String[] args) throws Exception {
		String appId = DustUtils.optGet(args, 0, "");
		String platform = DustUtils.optGet(args, 1, TOKEN_DUST_IDEA_JAVA17);

		start(appId, platform);
	}

	public static DustHandle start(String appId, String platform) throws Exception {
		long start = System.currentTimeMillis();

		try {
			DustMachine.Provider mp = createInstance(Class.forName(DUST_BOOT_SYS_CLASS), platform);
			MACHINE = mp.getMachine();
			
			for (Log bl : BOOT_LOG) {
				MACHINE.log(bl.date, bl.eventId, bl.params);
			}
			BOOT_LOG.clear();

			MACHINE.init();

			createInstance(Class.forName(DUST_BOOT_APP_CLASS), appId);

//			DustTest01.testMsg();

			MACHINE.begin();

			Dust.log(null, "Machine instance created.", appId);

//			DustTest01.testMsg();

			Dust.access(DustAccess.Commit, null, null);

		} catch ( Throwable ex) {
			for (Log bl : BOOT_LOG) {
				System.out.println(bl);
			}
			BOOT_LOG.clear();
		} finally {
			Dust.log(null, "Dust finished", System.currentTimeMillis() - start, "msec.");
		}

		return null;
	}

	@SuppressWarnings("deprecation")
	public static <RetType> RetType createInstance(Class cc, Object... args) {
		Constructor<Object> protectedConstructor = null;
		Constructor<Object> validConstructor = null;

		try {
			int al = args.length;

			if (0 == al) {
				validConstructor = cc.getConstructor();
			} else {
				for (Constructor<Object> c : cc.getConstructors()) {
					validConstructor = c;
					Class[] pt = c.getParameterTypes();
					if (al == pt.length) {
						int pi = 0;
						for (Class pcc : pt) {
							if (!pcc.isInstance(args[pi])) {
								validConstructor = null;
								break;
							}
						}
					}

					if (null != validConstructor) {
						break;
					}
				}
			}

			if (!validConstructor.isAccessible()) {
				validConstructor.setAccessible(true);
				protectedConstructor = validConstructor;
			}
			return (RetType) validConstructor.newInstance(args);

		} catch (Throwable e) {
			return DustException.wrap(e, "Creating agent", cc);
		} finally {
			if (null != protectedConstructor) {
				protectedConstructor.setAccessible(false);
			}
		}
	}

	public static void manageThread(DustThreadAction action, Object anchor) {
		MACHINE.manageThread(action, anchor);
	}
}
