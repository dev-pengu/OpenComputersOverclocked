local filesystem = require("filesystem")
local shell = require("shell")

-- Makes opl-flash runnable straight from the disk, wherever it was mounted.
local proxy = ...
for fs, path in filesystem.mounts() do
  if fs.address == proxy.address and path:find("^/mnt/") then
    shell.setPath(shell.getPath() .. ":" .. filesystem.concat(path, "bin"))
    break
  end
end
