/*
 * Copyright (c) 2026, Oveduumnakal
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.oveduumnakal.easywintertodt;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Plays a sound after the "Volume" setting is changed, so it can be heard outside a round. The sound waits until the
 * value has stayed put for a moment, so dragging or typing it gives one sound and not a burst.
 */
@Singleton
class VolumePreview
{
	/** How long the value has to stay put. */
	static final int PAUSE_MILLIS = 500;

	private final ScheduledExecutorService executor;
	private final RoundAlerts alerts;
	private ScheduledFuture<?> waiting;

	@Inject
	VolumePreview(ScheduledExecutorService executor, RoundAlerts alerts)
	{
		this.executor = executor;
		this.alerts = alerts;
	}

	/** The volume was changed: play a sound once it has stayed put. */
	synchronized void changed()
	{
		cancel();
		waiting = executor.schedule(alerts::playSample, PAUSE_MILLIS, TimeUnit.MILLISECONDS);
	}

	/**
	 * Drops the sound that is waiting. RuneLite reports a profile switch as changed settings and then as a new profile,
	 * so this is also how a profile switch stays silent.
	 */
	synchronized void cancel()
	{
		if (waiting != null)
			waiting.cancel(false);

		waiting = null;
	}
}
