/*
 * Copyright (c) 2025, 9Lite contributors. All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 *
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
 * FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
 * DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
 * SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
 * CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
 * OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package net.runelite.client.rt4;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BooleanSupplier;
import net.runelite.client.callback.ClientThread;

/**
 * The client thread, as far as the RT4 game loop can provide one.
 * <p>
 * RT4 runs everything on its own thread, so work handed here is queued and run
 * from the game tick. RuneLite's contract is that a supplier returning
 * {@code false} is called again on a later tick; the window title depends on it
 * while it waits for the player to exist after a login
 * ({@code ClientUI.onGameStateChanged}). An earlier version ran each supplier
 * once, which left the title showing the name from the previous session after
 * logging out and back in as somebody else.
 */
public final class Rt4ClientThread implements ClientThread
{
	private final Queue<BooleanSupplier> pending = new ConcurrentLinkedQueue<>();

	/**
	 * Runs the queued work; anything that returns {@code false} stays queued for
	 * the next tick. Called from the game tick, before the tick event is posted.
	 */
	public void runPending()
	{
		for (int i = pending.size(); i > 0; i--)
		{
			final BooleanSupplier task = pending.poll();
			if (task == null)
			{
				return;
			}

			final boolean done;
			try
			{
				done = task.getAsBoolean();
			}
			catch (RuntimeException ex)
			{
				// A failing task must not be retried for ever; report it once.
				ex.printStackTrace();
				continue;
			}

			if (!done)
			{
				pending.add(task);
			}
		}
	}

	@Override
	public boolean invokeLater(BooleanSupplier lambda)
	{
		pending.add(lambda);
		return true;
	}

	@Override
	public void invoke(Runnable runnable)
	{
		pending.add(() ->
		{
			runnable.run();
			return true;
		});
	}

	@Override
	public boolean isClientThread()
	{
		return true;
	}
}
