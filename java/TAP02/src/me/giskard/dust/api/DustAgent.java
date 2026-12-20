package me.giskard.dust.api;

public abstract class DustAgent implements DustConsts {
	public void init() throws Exception {
	}

	public DustHandle begin() throws Exception {
		return null;
	}

	public abstract DustHandle process() throws Exception;

	public DustHandle end(boolean commit) throws Exception {
		return null;
	}

	public void release() throws Exception {
	}

}
