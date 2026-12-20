package me.giskard.dust.core.machine;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

import gen.boot.DustGenBootConsts;
import me.giskard.dust.api.Dust;
import me.giskard.dust.api.DustHandle;
import me.giskard.dust.api.DustMachine;
import me.giskard.dust.core.utils.DustUtils;
import me.giskard.dust.core.utils.DustUtilsConsts;

@SuppressWarnings({ "unchecked", "rawtypes" })
public class DustMachineAgent extends DustMachine implements DustGenBootConsts, DustUtilsConsts, DustMachineConsts {

	static abstract class MachineComponent {
		protected final DustMachineAgent machine;

		public MachineComponent(DustMachineAgent machine) {
			this.machine = machine;
		}
	}

	DustMachineAgentAAA mcAaa = new DustMachineAgentAAA(this);
	DustMachineAgentCtx mcCtx = new DustMachineAgentCtx(this);
	DustMachineAgentIO mcIO = new DustMachineAgentIO(this);
	DustMachineAgentExec mcExec = new DustMachineAgentExec(this);

	static DustMachineHandle hAttCallStack;

	static DustMachineHandle hAttCtxApp;
	static DustMachineHandle hAttCtxDlg;
	static DustMachineHandle hAttCtxAgt;
	static DustMachineHandle hAttCtxMsg;

	private boolean running = false;

	public DustMachineAgent() {
		Set<DustMachineHandle> threads = DustMachineBoot.getMachineData(TOKEN_DUST_ATT_ALLTHREADS);
		DustMachineIdea iBootThread = DustMachineBoot.getIdea(threads.iterator().next());
		mcCtx.accessThread(DustAccess.Set, iBootThread);

		hAttCallStack = DustMachineBoot.getTokenHandle(TOKEN_DUST_ATT_CALL_STACK);

		hAttCtxApp = DustMachineBoot.getTokenHandle(TOKEN_DUST_ATT_CTX_APP);
		hAttCtxDlg = DustMachineBoot.getTokenHandle(TOKEN_DUST_ATT_CTX_DLG);
		hAttCtxAgt = DustMachineBoot.getTokenHandle(TOKEN_DUST_ATT_CTX_AGT);
		hAttCtxMsg = DustMachineBoot.getTokenHandle(TOKEN_DUST_ATT_CTX_MSG);
	}

	public boolean isRunning() {
		return running;
	}

	@Override
	protected synchronized void manageThread(DustThreadAction action, Object anchor) {
		mcCtx.manageThread(action, anchor);
	}

	@Override
	public synchronized DustHandle getHandle(String id, DustHandle type) {
		return mcIO.getHandle(id, type);
	}

	@Override
	protected void log(Date date, DustHandle eventId, Object... params) {
		System.out.println(Dust.Log.toString(date, eventId, params));
	}

	@Override
	public void init() throws Exception {
	}

	public DustHandle begin() throws Exception {
		access(DustAccess.Set, this, null, HANDLE_DUST_ATT_CTX_APP, HANDLE_DUST_ATT_AGENT_INSTANCE);

		mcIO.syncUnits(true);

		running = true;
		
		return null;
	}

	@Override
	public DustHandle process() throws Exception {
		DustHandle cmd = Dust.access(DustAccess.Peek, null, null, HANDLE_MIND_ATT_CMD);

		if (HANDLE_MISC_CMD_SYNCUNITS.equals(cmd)) {
			mcIO.syncUnits(true);
		}
		return null;
	}

	@Override
	protected <RetType> RetType access(DustAccess access, Object val, Object root, Object... path) {
		Object ret = null;
		int pidx = 0;
		boolean create = DustUtils.isCreate(access);

		DustCollType collType = DustUtils.getCollType(root);

//		Dust.log(null, "boot", "access", access, val, root, path);

		DustMachineIdea iAgt = mcCtx.getCtx(HANDLE_DUST_ATT_CTX_AGT);

		Object curr = root;
		DustMachineIdea iCurr = null;

		Object prev = null;
		Object lastKey = null;
		DustMachineHandle lastHandle = null;

		Object prevColl = null;
		DustMachineHandle prevHandle = (curr instanceof DustHandle) ? (DustMachineHandle) curr : null;
		DustMachineHandle prevAtt = null;

		/**
		 * Process the path
		 */

		if (null == curr) {
			if (path.length > 0) {
				Object p = path[0];
				curr = (-1 == DustUtils.indexOf(p, (Object[]) CTXS)) ? null : mcCtx.getCtx(p);
				if (null == curr) {
					for (DustHandle ch : CTXS) {
						DustMachineIdea ci = mcCtx.getCtx(ch);
						if ((null != ci) && ci.content.containsKey(p)) {
							curr = ci;
							break;
						}
					}

					if (null == curr) {
						if (create) {
							curr = mcCtx.getCtx(HANDLE_DUST_ATT_CTX_MSG);
						}
					}
				} else {
					++pidx;
				}
			} else {
				switch (access) {
				case Delete: {
					DustMachineHandle hh = (DustMachineHandle) val;
					if (null != hh) {
						Map m = hh.unit.content;
						((Map) m.get(HANDLE_DUST_ATT_UNIT_HANDLES)).remove(hh.id);
						((Map) m.get(HANDLE_DUST_ATT_UNIT_OBJECTS)).remove(hh);
					}
				}
					break;
				case Commit:
//					commitLocalObjects();
					return null;
				}
			}
		}

		for (; pidx < path.length; ++pidx) {
			Object p = path[pidx];

			if (p instanceof DustMachineHandle) {
				prevAtt = (DustMachineHandle) p;
			} else if (p instanceof Enum) {
				p = ((Enum) p).name();
			}

			curr = optResolveRef(curr);

			if (curr instanceof DustMachineIdea) {
				iCurr = (DustMachineIdea) curr;
				curr = iCurr.getContent();
				collType = DustCollType.Map;
			} else if (curr instanceof DustMachineHandle) {
				lastHandle = prevHandle = (DustMachineHandle) curr;
				iCurr = mcCtx.resolveHandle(prevHandle);
				curr = iCurr.getContent();
				collType = DustCollType.Map;
			} else if (null == curr) {
				if (create) {

					curr = (p instanceof Integer) ? new ArrayList() : new HashMap();

					if (null != prevColl) {
//						Dust.log(HANDLE_MISC_TAG_LEVEL_TRACE, "Should ensure using a local deep copy of the edited idea", iCurr.mh);
						/* curr = */ mcAaa.checkAccess(iAgt, DustAccess.Insert, iCurr, prevAtt, lastKey, null, curr);

						switch (collType) {
						case Arr:
							DustUtils.safePut((ArrayList) prevColl, (Integer) lastKey, val, false);
							break;
						case Map:
							((Map) prevColl).put(lastKey, curr);
							break;
						case One:
							break;
						case Set:
							((Set) prevColl).add(curr);
							break;
						}
					}
				} else {
					if (p instanceof Integer) {
						switch ((Integer) p) {
						case KEY_SIZE:
							curr = 0;
							break;
						case KEY_INDEXOF:
							curr = -1;
							break;
						}
					}
					break;
				}
				prevHandle = null;
			}

			prev = curr;
			collType = DustUtils.getCollType(prev);
			prevColl = (null == collType) ? null : prev;

			lastKey = p;

			if (curr instanceof ArrayList) {
				ArrayList al = (ArrayList) curr;
				Integer idx = (Integer) p;

				switch (idx) {
				case KEY_SIZE:
					curr = al.size();
					break;
				case KEY_ADD:
					curr = null;
					break;
				case KEY_INDEXOF:
					curr = al.indexOf(val);
					break;
				case KEY_MEMBEROF:
					lastKey = al.indexOf(val);
					break;
				default:
					curr = (idx < al.size()) ? al.get(idx) : null;
					break;
				}
			} else if (curr instanceof Map) {
				curr = DustUtils.isEqual(KEY_SIZE, p) ? ((Map) curr).size()
						: DustUtils.isEqual(KEY_MAP_KEYS, p) ? new ArrayList(((Map) curr).keySet()) : ((Map) curr).get(p);
			} else {
				curr = null;
			}

			/* curr = */ mcAaa.checkAccess(iAgt, create ? DustAccess.Get : DustAccess.Peek, iCurr, prevAtt, lastKey, null,
					curr);
		}

		curr = optResolveRef(curr);

		/**
		 * Spec handle tags
		 */

		if (HANDLE_MIND_ATT_TAGS.equals(prevAtt)) {
			if (curr instanceof Collection) {
				for (DustHandle ht : (Collection<DustHandle>) curr) {
					switch (access) {
					case Peek:
						if (DustUtils.isEqual(val, access(DustAccess.Peek, null, ht, HANDLE_MISC_ATT_PARENT))) {
//						if (DustUtils.isEqual(val, access(DustAccess.Peek, "", ht, HANDLE_MISC_ATT_PARENT, TOKEN_MIND_ATT_ID))) {
							return (RetType) ht;
						}
						break;
					}
				}
			} else {
				switch (access) {
				case Peek:
					return null;
				}
			}
		}

		/**
		 * Admin change
		 */

		Boolean change = null;
		boolean itemDel = false;

		switch (access) {
		case Delete:
			if (curr != null) {
				if (null != val) {
					if (curr instanceof Collection) {
						Collection pc = (Collection) curr;
						change = pc.contains(val);
						itemDel = true;
					} else if (curr instanceof Map) {
						change = ((Map) curr).containsValue(val);
						itemDel = true;
					}
				}

				if (!itemDel) {
					switch (collType) {
					case Arr:
						int lk = (int) lastKey;
						change = (0 <= lk) && (lk < ((ArrayList) prevColl).size());
						break;
					case Map:
						change = ((Map) prevColl).containsKey(lastKey);
						break;
					case One:
						change = true;
						break;
					case Set:
						change = ((Set) prevColl).contains(curr);
						break;
					}
				}
			}

			break;
		case Insert:
			switch (collType) {
			case Arr:
				change = true;
				break;
			case Map:
				change = (curr instanceof Set) ? !((Set) curr).contains(val) : !DustUtils.isEqual(curr, val);
				break;
			case One:
				break;
			case Set:
				change = !((Set) prevColl).contains(val);
				break;
			}

			break;
		case Reset:
			if (curr instanceof Map) {
				change = !((Map) curr).isEmpty();
			} else if (curr instanceof Collection) {
				change = !((Collection) curr).isEmpty();
			}

			break;
		case Set:
			if ((null != lastKey) && (null != prevColl)) {
				switch (collType) {
				case Arr:
					change = !DustUtils.isEqual(curr, val);
					break;
				case Map:
					change = !DustUtils.isEqual(curr, val);
					break;
				case One:
					break;
				case Set:
					change = !((Set) prevColl).contains(val);
					break;
				}
			}
			break;
		default:
			break;
		}

		if (Boolean.TRUE.equals(change)) {
			mcAaa.checkAccess(iAgt, access, iCurr, prevAtt, lastKey, curr, val);
			if (running && (null != prevHandle)) {
				if (iAgt.mh != prevHandle) {
					DustMachineIdea iNew = mcCtx.resolveHandle(prevHandle, true);
					if (iCurr != iNew) {
						iCurr = iNew;
						prevColl = iCurr.content;
					}
				} else {
					Dust.log(null, "Changing agent in place", prevHandle);
				}
			} else {
			}
		}

		/**
		 * Do the job
		 */

		switch (access) {
		case Check:

			boolean match = DustUtils.isEqual(val, curr);
			if (!match && (curr instanceof Collection)) {
				match = ((Collection) curr).contains(val);
			}
			ret = match;

			break;
		case Delete:
			if (curr != null) {
				if (itemDel) {
					if (curr instanceof Collection) {
						((Collection) curr).remove(val);
					} else if (curr instanceof Map) {
						((Map) curr).values().remove(val);
					}
				} else {
					switch (collType) {
					case Arr:
						((ArrayList) prevColl).remove((int) lastKey);
						break;
					case Map:
						((Map) prevColl).remove(lastKey);
						break;
					case One:
						break;
					case Set:
						((Set) prevColl).remove(val);
						break;
					}
				}
			}
			ret = curr;

			break;
		case Get:
			ret = (null == curr) ? val : curr;
			break;
		case Insert:
			if (!DustUtils.isEqual(curr, val) && (null != prevColl)) {
				switch (collType) {
				case Arr:
					DustUtils.safePut((ArrayList) prevColl, (Integer) lastKey, val, false);
					break;
				case Map:
					if (curr instanceof Set) {
						ret = ((Set) curr).add(val);
					} else {
						Set s = new HashSet<>();
						((Map) prevColl).put(lastKey, s);
						ret = s.add(val);
					}
					break;
				case One:
					break;
				case Set:
					ret = ((Set) prevColl).add(val);
					break;
				}
			}
			break;
		case Peek:
			if (collType == DustCollType.Set) {
				Iterator is = ((Set) prevColl).iterator();
				if (is.hasNext()) {
					curr = is.next();
				}
			}
			ret = (null == curr) ? val : curr;
			break;
		case Reset:
			if (curr instanceof Map) {
				((Map) curr).clear();
			} else if (curr instanceof Collection) {
				((Collection) curr).clear();
			}
			break;
		case Set:
			ret = curr;
			if ((null != lastKey) && (null != prevColl)) {
				switch (collType) {
				case Arr:
					DustUtils.safePut((ArrayList) prevColl, (Integer) lastKey, val, true);
					break;
				case Map:
					if (!DustUtils.isEqual(curr, val)) {
						((Map) prevColl).put(lastKey, val);

						int specIdx = DustUtils.indexOf(lastKey, HANDLE_MIND_ATT_TYPE, HANDLE_MIND_ATT_ID, HANDLE_MIND_ATT_UNIT);

						switch (specIdx) {
						case 0:
							((DustMachineHandle) lastHandle).type = (DustMachineHandle) val;
							break;
						case 1:
							((DustMachineHandle) lastHandle).id = (String) val;
							break;
						case 2:
							((DustMachineHandle) lastHandle).unit = mcCtx.resolveHandle((DustMachineHandle) val);
							break;
						}
					}
					break;
				case One:
					break;
				case Set:
					((Set) prevColl).add(val);
					break;
				}
			}

			break;
		case Visit:
			if (curr == null) {
				ret = (null == val) ? NOT_FOUND : val;
			} else {
				switch (DustUtils.getCollType(curr)) {
				case Arr:
				case Set:
					ret = curr;
					break;
				case Map:
					ret = ((Map) curr).entrySet();
					break;
				case One:
					ret = null;
					break;
				}
			}
			break;
		case Commit:
			Object ll = access(DustAccess.Peek, null, curr, HANDLE_MIND_ATT_LISTENERS);

			if (null != ll) {
				for (DustHandle l : (Collection<DustHandle>) ll) {
					ret = mcExec.notifyAgent((DustHandle) l, access, (DustHandle) curr);
				}
			} else {
				Dust.log(HANDLE_MISC_TAG_LEVEL_WARNING, "No listeners for message", curr);
			}
			break;
		}

		return (RetType) ret;
	}

	public Object optResolveRef(Object curr) {
		Object ret = curr;

		if ((curr instanceof DustHandle) && (!running || HANDLE_MIND_ASP_REFERENCE.equals(((DustHandle) curr).getType()))) {
			DustMachineIdea iRef = mcCtx.resolveHandle((DustHandle) curr);
			Collection trail = (Collection) iRef.content.get(HANDLE_MIND_ATT_TRAIL);

			if (null != trail) {
				Object target = iRef.content.get(HANDLE_MISC_ATT_TARGET);
				ret = access(DustAccess.Peek, null, target, trail.toArray());
			}
		}

		return ret;
	}

}
