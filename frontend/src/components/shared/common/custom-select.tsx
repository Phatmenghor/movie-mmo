import { useId } from "react";
import { AppSelect } from "@/components/custom/app-select";
import { Label } from "@/components/ui/label";
import { cn } from "@/lib/utils";

export interface SelectOption {
  value: string | undefined;
  label: string;
  disabled?: boolean;
}

interface CustomSelectProps {
  options: SelectOption[];
  value?: string;
  placeholder?: string;
  onValueChange: (value: string) => void;
  className?: string;
  disabled?: boolean;
  size?: "sm" | "md" | "lg";
  label?: string; // Add label prop
  required?: boolean; // Optional required indicator
}

export const CustomSelect: React.FC<CustomSelectProps> = ({
  options,
  value,
  placeholder = "Select option",
  onValueChange,
  className = "",
  disabled = false,
  size = "md",
  label = "Select option",
  required = false,
}) => {
  const id = useId();
  return (
    <div className="w-full min-w-0 space-y-1">
      {label && (
        <Label
          htmlFor={id}
          className="text-xs font-medium text-muted-foreground"
        >
          {label}
          {required && <span className="text-destructive ml-1">*</span>}
        </Label>
      )}
      <AppSelect
        id={id}
        value={value}
        onValueChange={onValueChange}
        disabled={disabled}
        placeholder={placeholder}
        size={size === "sm" ? "sm" : "md"}
        className={cn("w-full min-w-0 max-w-none", className)}
        options={options.map((option) => ({
          ...option,
          value: option.value ?? "All",
        }))}
      />
    </div>
  );
};
