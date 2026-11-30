type AvatarProps = {
  name: string;
  className?: string;
};

function Avatar({ name, className = "size-10 text-base" }: AvatarProps) {
  return (
    <span
      aria-hidden
      className={`grid shrink-0 place-items-center rounded-full bg-primary font-semibold text-white ${className}`}
    >
      {name.charAt(0).toUpperCase()}
    </span>
  );
}

export default Avatar;
