"use client";

import { Eye, EyeOff } from "lucide-react";
import { useState } from "react";
import { Input } from "@/components/ui/input";
import { vi } from "@/messages/vi";

export function PasswordInput(props: Omit<React.ComponentProps<"input">, "type" | "className">) {
  const [visible, setVisible] = useState(false);
  const Icon = visible ? EyeOff : Eye;
  return (
    <div className="relative">
      <Input {...props} type={visible ? "text" : "password"} className="pr-11" />
      <button
        type="button"
        aria-label={visible ? vi.auth.hidePassword : vi.auth.showPassword}
        onClick={() => setVisible(!visible)}
        className="absolute inset-y-0 right-0 flex w-11 cursor-pointer items-center justify-center rounded-lg text-muted-foreground transition-colors duration-150 hover:text-foreground"
      >
        <Icon aria-hidden size={20} strokeWidth={1.5} />
      </button>
    </div>
  );
}
