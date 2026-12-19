import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { Label } from "@/components/ui/label";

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
  const sizeClasses = {
    sm: "h-10 text-sm",
    md: "h-10 text-sm",
    lg: "h-10 text-base",
  };

  return (
    <div className="w-full min-w-0 space-y-1">
      {label && (
        <Label className="text-xs font-medium text-muted-foreground">
          {label}
          {required && <span className="text-destructive ml-1">*</span>}
        </Label>
      )}
      <Select value={value} onValueChange={onValueChange} disabled={disabled}>
        <SelectTrigger
          className={`w-full min-w-0 ${sizeClasses[size]} ${className}`}
        >
          <SelectValue placeholder={placeholder} />
        </SelectTrigger>
        <SelectContent>
          {options.map((option) => (
            <SelectItem
              key={option.value}
              value={option.value == undefined ? "All" : option.value}
              disabled={option.disabled}
              className={sizeClasses[size]}
            >
              {option.label}
            </SelectItem>
          ))}
        </SelectContent>
      </Select>
    </div>
  );
};
