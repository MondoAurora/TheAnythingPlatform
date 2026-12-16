package me.giskard.dust.mod.dev;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import me.giskard.dust.core.Dust;
import me.giskard.dust.core.DustConsts;
import me.giskard.dust.core.DustConsts.DustAgent;
import me.giskard.dust.core.dev.DustDevConsts;
import me.giskard.dust.core.machine.DustMachineUtils;
import me.giskard.dust.core.utils.DustUtils;
import me.giskard.dust.core.utils.DustUtilsFile;
import me.giskard.dust.mod.mvel.DustExprMvelUtils;

@SuppressWarnings({ "rawtypes", "unchecked" })
public class DustDevGenSourceMvelAgent extends DustAgent implements DustDevConsts, DustConsts {

	static Set<String> SKIP_KEYS = new HashSet<String>();

	static {
		SKIP_KEYS.add(TOKEN_MIND_ATT_ID);
		SKIP_KEYS.add(TOKEN_MIND_ATT_TYPE);
		SKIP_KEYS.add(TOKEN_MIND_ATT_UNIT);
		SKIP_KEYS.add(TOKEN_DEV_ATT_BOOT_TOKENS);
	}

	@Override
	protected Object process(DustAccess access) throws Exception {

		DustHandle data = Dust.access(DustAccess.Peek, null, null, TOKEN_MISC_ATT_DATA);

		if (null != data) {
			genBootApp("localStore/TAP/DustGenBootApp.java.mvel");
		}

		return null;
	}

	public static void genBootApp(String template) throws Exception {
		DustHandle hProject = Dust.access(DustAccess.Get, null, null, TOKEN_MISC_ATT_DATA);
		Collection<DustHandle> nodes = Dust.access(DustAccess.Peek, null, hProject, TOKEN_MISC_ATT_MEMBERS);

		DustHandle projectPlatform = Dust.access(DustAccess.Get, null, hProject, TOKEN_DUST_ATT_PLATFORM);

		if (null != nodes) {
			String targetPath = Dust.access(DustAccess.Get, null, hProject, TOKEN_MISC_ATT_PATH);
			File r = new File(targetPath);

			Map<String, Object> appDefs = new TreeMap<>();

			for (DustHandle hNode : nodes) {

				Map<DustHandle, DustHandle> impl = new HashMap<DustHandle, DustHandle>();

				Collection<DustHandle> modules = Dust.access(DustAccess.Get, Collections.EMPTY_LIST, hNode,
						TOKEN_MISC_ATT_PARENT, TOKEN_DUST_ATT_MODULES);

				for (DustHandle mod : modules) {
					DustHandle mu = mod.getUnit();
					for (DustHandle h : DustMachineUtils.getUnitMembers(mu)) {
						if (TOKEN_DUST_ASP_IMPLEMENTATION.equals(h.getType().getId())) {
							DustHandle target = Dust.access(DustAccess.Get, null, h, TOKEN_MISC_ATT_TARGET);
							DustHandle implPlatform = Dust.access(DustAccess.Get, null, h, TOKEN_DUST_ATT_PLATFORM);

							if (projectPlatform == implPlatform) {
								impl.put(target, h);
							} else {
								DustHandle currImpl = impl.get(target);

								DustHandle knownImplPlatform = (null == currImpl) ? null
										: Dust.access(DustAccess.Get, null, currImpl, TOKEN_DUST_ATT_PLATFORM);

								if (projectPlatform != knownImplPlatform) {
									boolean compat = Dust.access(DustAccess.Check, implPlatform, projectPlatform, TOKEN_MIND_ATT_EXTENDS);
									if (compat) {
										impl.put(target, h);
									}
								}
							}
						}
					}
				}

				Map currAppData = DustUtils.safeGet(appDefs, SORTEDMAP_CREATOR, hNode.getId());

				Map<String, DustHandle> keyMap = new TreeMap<String, DustHandle>();
				Map<String, Collection> actions = DustUtils.safeGet(currAppData, SORTEDMAP_CREATOR, "graphActions");

				String kCtxApp = addToken(Dust.getHandle(TOKEN_DUST_ATT_CTX_APP), keyMap, actions, false);
				String kBinRes = addToken(Dust.getHandle(TOKEN_DUST_ATT_BINARY_RESOLVER), keyMap, actions, false);
				String kUnitHandler = addToken(Dust.getHandle(TOKEN_STREAM_ATT_UNIT_HANDLER), keyMap, actions, false);
				String kAttNode = addToken(Dust.getHandle(TOKEN_DUST_ATT_NODE), keyMap, actions, false);
				
				String kUnitHandlerKey = addToken(Dust.access(DustAccess.Peek, null, hNode, TOKEN_STREAM_ATT_UNIT_HANDLER), keyMap, actions, true);

				Collection<DustHandle> bootIdeas = Dust.access(DustAccess.Peek, Collections.EMPTY_LIST, hNode,
						TOKEN_DEV_ATT_BOOT_IDEAS);
				for (DustHandle hToken : bootIdeas) {
					addToken(hToken, keyMap, actions, true);
				}

				Map<String, String> currAtts = DustUtils.safeGet(currAppData, SORTEDMAP_CREATOR, "attributes");
				Map<String, String> currIdeas = DustUtils.safeGet(currAppData, SORTEDMAP_CREATOR, "ideas");
				Map<String, String> binaries = DustUtils.safeGet(currAppData, SORTEDMAP_CREATOR, "binaries");

				for (Map.Entry<String, DustHandle> ei : keyMap.entrySet()) {
					DustHandle val = ei.getValue();
					String key = ei.getKey();
					
					if ( TOKEN_MIND_ASP_ATTRIBUTE == val.getType().getId() ) {
						currAtts.put(key, val.getId());
					} else {
						currIdeas.put(key, val.getId());
						
						DustHandle hImpl = impl.get(val);
						if ( null != hImpl ) {
							String cn = Dust.access(DustAccess.Peek, null, hImpl, TOKEN_MISC_ATT_KEY);
							binaries.put(key, cn);
						}
					}
				}

				currAppData.put("kBinRes", kBinRes);
				currAppData.put("kCtxApp", kCtxApp);
				currAppData.put("kAttNode", kAttNode);
				currAppData.put("kUnitHandlerKey", kUnitHandlerKey);
				currAppData.put("kUnitHandler", kUnitHandler);
			}

			String cp = DUST_BOOT_APP_CLASS.replace('.', '/');
			File f = new File(r, cp + ".java");
			DustUtilsFile.ensureDir(f.getParentFile());

			try (OutputStream os = new FileOutputStream(f)) {
				Map m = new TreeMap();
				m.put("appDefs", appDefs);
				m.put("timestamp", "// Generation timestamp " + DustUtils.strTime());
				DustExprMvelUtils.writeTemplate(template, m, os);
			}
		}
	}

	private static void optAddAction(Map<String, DustHandle> keyMap, Map<String, Collection> actions, Object val, String idea, DustHandle hAtt, boolean arr) {
		if (null == val) {
			return;
		}
		String att = addToken(hAtt, keyMap, actions, false);
		
		Map ad = new TreeMap();
		ad.put("cmd", (arr ? "Insert" : "Set"));
		ad.put("val", val);
		ad.put("idea", idea);
		ad.put("path", arr ? att + ", KEY_ADD" : att);
		
		Collection actSet = DustUtils.safeGet(actions, SET_CREATOR, idea);
		actSet.add(ad);
	}

	public static String addToken(DustHandle hToken, Map<String, DustHandle> keyMap, Map<String, Collection> actions, boolean recursive) {
		if ( null == hToken ) {
			return null;
		}
		
		String key = DustUtils.getJavaId(hToken);

		if (null == keyMap.put(key, hToken)) {
			if ( recursive ) {
				for (String an : DustMachineUtils.getAttNames(hToken)) {
					if (SKIP_KEYS.contains(an)) {
						continue;
					}
					DustHandle hAtt = Dust.getHandle(an);

					addToken(hAtt, keyMap, actions, false);
					
					Object o = Dust.access(DustAccess.Peek, null, hToken, an);
					if (o instanceof DustHandle) {
						o = addToken((DustHandle) o, keyMap, actions, true);
					} else if (o instanceof Collection) {
						for (Object o2 : (Collection) o) {
							if (o2 instanceof DustHandle) {
								o2 = addToken((DustHandle) o2, keyMap, actions, true);
							}
							optAddAction(keyMap, actions, o2, key, hAtt, true);
						}
						o = null;
					} else if (o instanceof String) {
						o = "\"" + o + "\"";
					}
					
					optAddAction(keyMap, actions, o, key, hAtt, false);
				}
			}
		}
		return key;
	}
}
