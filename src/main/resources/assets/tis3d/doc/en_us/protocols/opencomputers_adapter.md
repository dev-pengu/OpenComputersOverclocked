# OpenComputers Adapter
![Freeeedooooooom!](block:open_computers_rebooted:adapter)

The adapter's serial interface does not implement a hard-coded protocol. Instead, the protocol is defined by the software running on the computer connected to the adapter, which sees it as a `serial_port` component.

The adapter keeps a small buffer (128 values) for values passed along in either direction. By default, the adapter does not read from the serial port module: reading has to be enabled first.

- `setReading(enabled)` sets whether the adapter accepts values written by the serial port module.
- `read()` returns the next value written by the serial port module, or nothing if there is none.
- `write(value)` queues a value for the serial port module to read. It returns `false` if the buffer is full.

The serial port module has to face an open side of the adapter. The buffers are cleared when the TIS-3D computer shuts down.
