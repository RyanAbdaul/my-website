"""Only on a developer's machine: passes requests from a local port on to the code runner's socket.

Docker on a Mac can't share a socket with programs outside it, and the runner itself must not have a network.
This one has a network and never runs any student's code.
"""
import asyncio


async def pump(reader, writer):
    try:
        while data := await reader.read(65536):
            writer.write(data)
            await writer.drain()
    except OSError:
        pass
    finally:
        writer.close()


async def pass_on(reader, writer):
    try:
        runner_reader, runner_writer = await asyncio.open_unix_connection("/run/code-runner/runner.sock")
    except OSError:
        writer.close()  # the backend sees no answer and asks again later
        return
    await asyncio.gather(pump(reader, runner_writer), pump(runner_reader, writer))


async def main():
    async with await asyncio.start_server(pass_on, "0.0.0.0", 5055) as server:
        await server.serve_forever()


asyncio.run(main())
