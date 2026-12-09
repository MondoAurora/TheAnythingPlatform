package me.giskard.dust.core.machine;

import gen.boot.DustGenBootConsts;
import me.giskard.dust.api.Dust;
import me.giskard.dust.api.DustAgent;
import me.giskard.dust.api.DustException;
import me.giskard.dust.api.DustHandle;
import me.giskard.dust.core.utils.DustUtilsConsts;

@SuppressWarnings({ "rawtypes" })
//@SuppressWarnings({ "unchecked", "rawtypes" })
public class DustMachineAgentExec extends DustMachineAgent.MachineComponent
		implements DustGenBootConsts, DustUtilsConsts, DustMachineConsts {

//	DustMachineAgentCtx mcCtx;

	DustMachineAgentExec(DustMachineAgent machine) {
		super(machine);
//		mcCtx = machine.mcCtx;
	}

	protected <RetType> RetType notifyAgent(DustHandle hAgent, DustAccess access, DustHandle hMessage) {

		Object agent = machine.optResolveRef(hAgent);
//		hAgent = (DustHandle) optResolveRef(hAgent);
		DustAgent agt = machine.access(DustAccess.Get, null, agent, HANDLE_DUST_ATT_AGENT_INSTANCE);
		DustMachineIdea iThread = null;
//		DustMachineIdea iThread = THREADS.get();

		try {
//			DustMachineIdea iApp = getCtx(hAttCtxApp);
//		DustHandle hCtx = getHandle(iApp.mh, HANDLE_DUST_ASP_CALL_CONTEXT, null, true);

			iThread = machine.mcCtx.openContextOnCurrentThread(hAgent, hMessage);

			if (null == agt) {
				DustHandle hNarrative = machine.access(DustAccess.Get, null, hAgent, HANDLE_MIND_ATT_NARRATIVE);

				Object o = machine.access(DustAccess.Get, null, null, HANDLE_DUST_ATT_CTX_APP, HANDLE_DUST_ATT_BINARY_RESOLVER,
						hNarrative);

				String cn;
				DustHandle hImpl = null;

				if (o instanceof String) {
					cn = (String) o;
				} else {
					hImpl = (DustHandle) o;
					cn = machine.access(DustAccess.Get, null, hImpl, HANDLE_MISC_ATT_KEY);
				}

				if (null == cn) {
					Dust.log(HANDLE_MISC_TAG_LEVEL_ERROR, "No class configured for narrative ", hNarrative, "agent", hAgent,
							"message", hMessage);
					return null;
				}

				Class ca = Class.forName(cn);
				agt = Dust.createInstance(ca);
				machine.access(DustAccess.Set, agt, hAgent, HANDLE_DUST_ATT_AGENT_INSTANCE);
				if (null != hImpl) {
					machine.access(DustAccess.Set, hImpl, hAgent, HANDLE_DUST_ATT_AGENT_IMPLEMENTATION);
				}

				agt.init();
			}

			agt.process();
		} catch (Throwable e) {
			DustException.wrap(e);
		} finally {
			DustMachineIdea iCtx = machine.access(DustAccess.Delete, null, iThread, HANDLE_DUST_ATT_CALL_STACK, 0);
			if (null != iCtx) {
				machine.access(DustAccess.Delete, iCtx.mh, null);
			}
		}

		return null;
	}

}
